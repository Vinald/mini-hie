package ug.minihie.condition;

import ca.uhn.fhir.rest.client.api.IGenericClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import ug.minihie.coding.IcdCode;
import ug.minihie.coding.IcdCodeRepository;
import ug.minihie.common.NotFoundException;
import ug.minihie.encounter.Encounter;
import ug.minihie.encounter.EncounterRepository;
import ug.minihie.fhir.ConditionFhirMapper;
import ug.minihie.patient.Patient;
import ug.minihie.patient.PatientRepository;
import ug.minihie.security.CurrentUserProvider;
import ug.minihie.security.PatientAccessGuard;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class ConditionService {

    private static final Logger log = LoggerFactory.getLogger(ConditionService.class);

    private final ConditionRepository conditionRepository;
    private final EncounterRepository encounterRepository;
    private final PatientRepository patientRepository;
    private final IcdCodeRepository icdCodeRepository;
    private final ConditionFhirMapper conditionFhirMapper;
    private final IGenericClient fhirClient;
    private final CurrentUserProvider currentUserProvider;
    private final PatientAccessGuard patientAccessGuard;

    public ConditionService(ConditionRepository conditionRepository, EncounterRepository encounterRepository,
                             PatientRepository patientRepository, IcdCodeRepository icdCodeRepository,
                             ConditionFhirMapper conditionFhirMapper, IGenericClient fhirClient,
                             CurrentUserProvider currentUserProvider, PatientAccessGuard patientAccessGuard) {
        this.conditionRepository = conditionRepository;
        this.encounterRepository = encounterRepository;
        this.patientRepository = patientRepository;
        this.icdCodeRepository = icdCodeRepository;
        this.conditionFhirMapper = conditionFhirMapper;
        this.fhirClient = fhirClient;
        this.currentUserProvider = currentUserProvider;
        this.patientAccessGuard = patientAccessGuard;
    }

    public ConditionResponse create(UUID encounterId, ConditionRequest request) {
        Encounter encounter = encounterRepository.findById(encounterId)
                .orElseThrow(() -> new NotFoundException("encounter not found: " + encounterId));

        // A diagnosis is recorded at the encounter's clinic - the
        // clinician must belong to that clinic, same reasoning as
        // EncounterService.create.
        currentUserProvider.requireClinic(encounter.getClinicId());

        IcdCode icdCode = icdCodeRepository.findById(request.icdCode())
                .orElseThrow(() -> new NotFoundException("icd code not found: " + request.icdCode()));

        Condition condition = new Condition(
                UUID.randomUUID(), encounterId, encounter.getPatientId(),
                icdCode.getCode(), icdCode.getDisplay(), Instant.now());

        condition = conditionRepository.save(condition);
        mirrorToFhir(condition, encounter);

        return ConditionResponse.from(condition);
    }

    public List<ConditionResponse> listByPatient(UUID patientId) {
        Patient patient = patientRepository.findById(patientId)
                .orElseThrow(() -> new NotFoundException("patient not found: " + patientId));

        // Diagnosis history is exactly the kind of cross-clinic data
        // Stage 4's consent rule exists for - same check as
        // PatientService.getById.
        patientAccessGuard.assertCanView(patientId, patient.getClinicId(), "VIEW_CONDITIONS");

        return conditionRepository.findByPatientIdOrderByRecordedAtAsc(patientId)
                .stream()
                .map(ConditionResponse::from)
                .toList();
    }

    // Same "log and continue" approach as the Stage 1 services - see
    // PatientService.mirrorToFhir for why a HAPI outage shouldn't block a
    // diagnosis from being recorded in our own system.
    private void mirrorToFhir(Condition condition, Encounter encounter) {
        Patient patient = patientRepository.findById(condition.getPatientId()).orElse(null);
        if (patient == null || patient.getFhirId() == null) {
            log.warn("skipping FHIR mirror for condition {}: patient has no fhirId", condition.getId());
            return;
        }
        try {
            org.hl7.fhir.r4.model.Condition fhirCondition =
                    conditionFhirMapper.toFhir(condition, patient.getFhirId(), encounter.getFhirId());
            ca.uhn.fhir.rest.api.MethodOutcome outcome = fhirClient.create().resource(fhirCondition).execute();
            condition.setFhirId(outcome.getId().getIdPart());
            conditionRepository.save(condition);
        } catch (Exception e) {
            log.warn("could not mirror condition {} to FHIR server: {}", condition.getId(), e.getMessage());
        }
    }
}
