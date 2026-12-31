package ug.minihie.encounter;

import ca.uhn.fhir.rest.client.api.IGenericClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import ug.minihie.clinic.ClinicRepository;
import ug.minihie.common.NotFoundException;
import ug.minihie.fhir.EncounterFhirMapper;
import ug.minihie.patient.Patient;
import ug.minihie.patient.PatientRepository;
import ug.minihie.security.CurrentUserProvider;
import ug.minihie.security.PatientAccessGuard;

import java.util.UUID;

@Service
public class EncounterService {

    private static final Logger log = LoggerFactory.getLogger(EncounterService.class);

    private final EncounterRepository encounterRepository;
    private final PatientRepository patientRepository;
    private final ClinicRepository clinicRepository;
    private final EncounterFhirMapper encounterFhirMapper;
    private final IGenericClient fhirClient;
    private final CurrentUserProvider currentUserProvider;
    private final PatientAccessGuard patientAccessGuard;

    public EncounterService(EncounterRepository encounterRepository, PatientRepository patientRepository,
                             ClinicRepository clinicRepository, EncounterFhirMapper encounterFhirMapper,
                             IGenericClient fhirClient, CurrentUserProvider currentUserProvider,
                             PatientAccessGuard patientAccessGuard) {
        this.encounterRepository = encounterRepository;
        this.patientRepository = patientRepository;
        this.clinicRepository = clinicRepository;
        this.encounterFhirMapper = encounterFhirMapper;
        this.fhirClient = fhirClient;
        this.currentUserProvider = currentUserProvider;
        this.patientAccessGuard = patientAccessGuard;
    }

    public EncounterResponse create(UUID patientId, EncounterRequest request) {
        Patient patient = patientRepository.findById(patientId)
                .orElseThrow(() -> new NotFoundException("patient not found: " + patientId));

        if (!clinicRepository.existsById(request.clinicId())) {
            throw new NotFoundException("clinic not found: " + request.clinicId());
        }

        // A visit is recorded at whichever clinic the patient is
        // physically at - which may not be their own registering clinic
        // (that's the cross-clinic scenario this whole project models) -
        // but the clinician doing the recording must actually belong to
        // that clinic.
        currentUserProvider.requireClinic(request.clinicId());

        Encounter encounter = new Encounter(
                UUID.randomUUID(),
                patientId,
                request.clinicId(),
                request.status(),
                request.encounterClass(),
                request.startedAt(),
                request.endedAt(),
                request.reasonText());

        encounter = encounterRepository.save(encounter);
        mirrorToFhir(encounter, patient.getFhirId());

        return EncounterResponse.from(encounter);
    }

    public EncounterResponse getById(UUID id) {
        Encounter encounter = encounterRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("encounter not found: " + id));
        Patient patient = patientRepository.findById(encounter.getPatientId())
                .orElseThrow(() -> new NotFoundException("patient not found: " + encounter.getPatientId()));

        // A single visit is still part of the patient's history - same
        // consent rule as PatientService.getById (see PatientAccessGuard).
        patientAccessGuard.assertCanView(patient.getId(), patient.getClinicId(), "VIEW_ENCOUNTER");
        return EncounterResponse.from(encounter);
    }

    // Same "log and continue" approach as PatientService.mirrorToFhir - and
    // skipped entirely if the patient itself has no FHIR id yet, since a
    // FHIR Encounter can't reference a FHIR Patient that doesn't exist.
    private void mirrorToFhir(Encounter encounter, String patientFhirId) {
        if (patientFhirId == null) {
            log.warn("skipping FHIR mirror for encounter {}: patient has no fhirId", encounter.getId());
            return;
        }
        try {
            org.hl7.fhir.r4.model.Encounter fhirEncounter = encounterFhirMapper.toFhir(encounter, patientFhirId);
            ca.uhn.fhir.rest.api.MethodOutcome outcome = fhirClient.create().resource(fhirEncounter).execute();
            encounter.setFhirId(outcome.getId().getIdPart());
            encounterRepository.save(encounter);
        } catch (Exception e) {
            log.warn("could not mirror encounter {} to FHIR server: {}", encounter.getId(), e.getMessage());
        }
    }
}
