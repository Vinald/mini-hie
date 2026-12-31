package ug.minihie.patient;

import ca.uhn.fhir.rest.client.api.IGenericClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import ug.minihie.audit.AuditLogService;
import ug.minihie.clinic.ClinicRepository;
import ug.minihie.common.NotFoundException;
import ug.minihie.encounter.EncounterRepository;
import ug.minihie.encounter.EncounterResponse;
import ug.minihie.fhir.PatientFhirMapper;
import ug.minihie.matching.MatchCandidate;
import ug.minihie.matching.MatchCandidateRepository;
import ug.minihie.matching.MatchOutcome;
import ug.minihie.matching.PatientMatcher;
import ug.minihie.security.AuthenticatedUser;
import ug.minihie.security.CurrentUserProvider;
import ug.minihie.security.PatientAccessGuard;
import ug.minihie.security.Role;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class PatientService {

    private static final Logger log = LoggerFactory.getLogger(PatientService.class);

    private final PatientRepository patientRepository;
    private final ClinicRepository clinicRepository;
    private final EncounterRepository encounterRepository;
    private final PatientFhirMapper patientFhirMapper;
    private final IGenericClient fhirClient;
    private final PatientMatcher patientMatcher;
    private final MatchCandidateRepository matchCandidateRepository;
    private final CurrentUserProvider currentUserProvider;
    private final PatientAccessGuard patientAccessGuard;
    private final AuditLogService auditLogService;

    public PatientService(PatientRepository patientRepository, ClinicRepository clinicRepository,
                           EncounterRepository encounterRepository, PatientFhirMapper patientFhirMapper,
                           IGenericClient fhirClient, PatientMatcher patientMatcher,
                           MatchCandidateRepository matchCandidateRepository, CurrentUserProvider currentUserProvider,
                           PatientAccessGuard patientAccessGuard, AuditLogService auditLogService) {
        this.patientRepository = patientRepository;
        this.clinicRepository = clinicRepository;
        this.encounterRepository = encounterRepository;
        this.patientFhirMapper = patientFhirMapper;
        this.fhirClient = fhirClient;
        this.patientMatcher = patientMatcher;
        this.matchCandidateRepository = matchCandidateRepository;
        this.currentUserProvider = currentUserProvider;
        this.patientAccessGuard = patientAccessGuard;
        this.auditLogService = auditLogService;
    }

    public PatientRegistrationResponse register(PatientRegistrationRequest request) {
        if (!clinicRepository.existsById(request.clinicId())) {
            throw new NotFoundException("clinic not found: " + request.clinicId());
        }

        // A clinician can only register patients at their own clinic -
        // see CurrentUserProvider.requireClinic.
        currentUserProvider.requireClinic(request.clinicId());

        MatchOutcome outcome = patientMatcher.evaluate(request);

        if (outcome.type() == MatchOutcome.Type.AUTO_MATCH) {
            Patient existing = patientRepository.findById(outcome.autoMatchedPatientId())
                    .orElseThrow(() -> new NotFoundException("patient not found: " + outcome.autoMatchedPatientId()));

            // Without this, a clinician could learn another clinic's full
            // patient record (name, DOB, national id, phone) just by
            // attempting to register a matching patient - auto-match
            // returning data is still "viewing" that patient's record and
            // needs the same consent check as PatientService.getById.
            patientAccessGuard.assertCanView(existing.getId(), existing.getClinicId(), "VIEW_PATIENT_VIA_AUTO_MATCH");

            return new PatientRegistrationResponse(PatientResponse.from(existing), "AUTO_MATCHED", List.of());
        }

        Patient patient = new Patient(
                UUID.randomUUID(),
                request.givenName(),
                request.familyName(),
                request.birthDate(),
                request.gender(),
                request.nationalId(),
                request.phone(),
                request.clinicId(),
                Instant.now());

        patient = patientRepository.save(patient);
        mirrorToFhir(patient);

        if (outcome.type() == MatchOutcome.Type.POSSIBLE_MATCH) {
            List<PatientRegistrationResponse.PossibleMatch> possibleMatches = recordPossibleMatches(patient.getId(), outcome);
            return new PatientRegistrationResponse(PatientResponse.from(patient), "POSSIBLE_MATCH", possibleMatches);
        }

        return new PatientRegistrationResponse(PatientResponse.from(patient), "CREATED", List.of());
    }

    // Queues each candidate PatientMatcher wasn't confident about for human
    // review, rather than silently picking one - see docs/DESIGN.md Stage 2
    // on why the "possible match" outcome exists at all.
    private List<PatientRegistrationResponse.PossibleMatch> recordPossibleMatches(UUID newPatientId, MatchOutcome outcome) {
        Instant now = Instant.now();
        List<PatientRegistrationResponse.PossibleMatch> response = new java.util.ArrayList<>();

        for (MatchOutcome.Candidate candidate : outcome.possibleMatches()) {
            MatchCandidate matchCandidate = new MatchCandidate(
                    UUID.randomUUID(), newPatientId, candidate.patientId(), candidate.score(),
                    candidate.breakdown(), now);
            matchCandidateRepository.save(matchCandidate);
            response.add(new PatientRegistrationResponse.PossibleMatch(candidate.patientId(), candidate.score()));
        }

        return response;
    }

    public PatientDetailResponse getById(UUID id) {
        Patient patient = patientRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("patient not found: " + id));

        // Stage 4's consent enforcement point - throws if this caller
        // isn't allowed to see this patient at all. See PatientAccessGuard.
        patientAccessGuard.assertCanView(id, patient.getClinicId(), "VIEW_PATIENT");

        List<EncounterResponse> encounters = encounterRepository.findByPatientIdOrderByStartedAtAsc(id)
                .stream()
                .map(EncounterResponse::from)
                .toList();

        return new PatientDetailResponse(PatientResponse.from(patient), encounters);
    }

    public List<PatientResponse> listByClinic(UUID clinicId) {
        AuthenticatedUser user = currentUserProvider.current();
        if (user.role() == Role.CLINICIAN && !clinicId.equals(user.clinicId())) {
            throw new org.springframework.security.access.AccessDeniedException(
                    "clinicians may only list patients at their own clinic");
        }

        return patientRepository.findByClinicId(clinicId)
                .stream()
                .map(PatientResponse::from)
                .toList();
    }

    // Stage 6's one editable write path - see docs/DESIGN.md. Used both by
    // PatientController's PATCH endpoint directly and by
    // ug.minihie.sync.SyncBatchService for an UPSERT_PATIENT_CONTACT
    // operation, so the optimistic-concurrency check only has to live in
    // one place.
    public PatientResponse updateContact(UUID patientId, PatientContactUpdateRequest request) {
        Patient patient = patientRepository.findById(patientId)
                .orElseThrow(() -> new NotFoundException("patient not found: " + patientId));

        currentUserProvider.requireClinic(patient.getClinicId());

        if (patient.getVersion() != request.expectedVersion()) {
            throw new IllegalStateException("patient " + patientId + " was modified since version "
                    + request.expectedVersion() + " (current version is " + patient.getVersion() + ")");
        }

        patient.updateContact(request.phone(), request.nationalId());
        patient = patientRepository.save(patient);

        auditLogService.record("UPDATE_PATIENT_CONTACT", patientId, "updated by " + currentUserProvider.current().username());

        return PatientResponse.from(patient);
    }

    // Creates the matching FHIR Patient resource on the HAPI server and
    // stores its id back on our own row. Failures here are logged and
    // swallowed rather than rolling back registration - the HAPI server
    // being briefly unreachable shouldn't stop a clinic from registering a
    // patient in our own system, which is the source of truth either way.
    private void mirrorToFhir(Patient patient) {
        try {
            org.hl7.fhir.r4.model.Patient fhirPatient = patientFhirMapper.toFhir(patient);
            ca.uhn.fhir.rest.api.MethodOutcome outcome = fhirClient.create().resource(fhirPatient).execute();
            patient.setFhirId(outcome.getId().getIdPart());
            patientRepository.save(patient);
        } catch (Exception e) {
            log.warn("could not mirror patient {} to FHIR server: {}", patient.getId(), e.getMessage());
        }
    }
}
