package ug.minihie.patient;

import ca.uhn.fhir.rest.client.api.IGenericClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import ug.minihie.clinic.ClinicRepository;
import ug.minihie.common.NotFoundException;
import ug.minihie.encounter.EncounterRepository;
import ug.minihie.encounter.EncounterResponse;
import ug.minihie.fhir.PatientFhirMapper;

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

    public PatientService(PatientRepository patientRepository, ClinicRepository clinicRepository,
                           EncounterRepository encounterRepository, PatientFhirMapper patientFhirMapper,
                           IGenericClient fhirClient) {
        this.patientRepository = patientRepository;
        this.clinicRepository = clinicRepository;
        this.encounterRepository = encounterRepository;
        this.patientFhirMapper = patientFhirMapper;
        this.fhirClient = fhirClient;
    }

    public PatientResponse register(PatientRegistrationRequest request) {
        if (!clinicRepository.existsById(request.clinicId())) {
            throw new NotFoundException("clinic not found: " + request.clinicId());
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

        return PatientResponse.from(patient);
    }

    public PatientDetailResponse getById(UUID id) {
        Patient patient = patientRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("patient not found: " + id));

        List<EncounterResponse> encounters = encounterRepository.findByPatientIdOrderByStartedAtAsc(id)
                .stream()
                .map(EncounterResponse::from)
                .toList();

        return new PatientDetailResponse(PatientResponse.from(patient), encounters);
    }

    public List<PatientResponse> listByClinic(UUID clinicId) {
        return patientRepository.findByClinicId(clinicId)
                .stream()
                .map(PatientResponse::from)
                .toList();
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
