package ug.minihie.labs;

import ca.uhn.fhir.rest.client.api.IGenericClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import ug.minihie.encounter.Encounter;
import ug.minihie.encounter.EncounterRepository;
import ug.minihie.fhir.ObservationFhirMapper;
import ug.minihie.patient.Patient;
import ug.minihie.patient.PatientRepository;
import ug.minihie.security.CurrentUserProvider;

import java.time.Instant;
import java.util.UUID;

@Service
public class ObservationService {

    private static final Logger log = LoggerFactory.getLogger(ObservationService.class);

    private final ObservationRepository observationRepository;
    private final ServiceRequestService serviceRequestService;
    private final PatientRepository patientRepository;
    private final EncounterRepository encounterRepository;
    private final ObservationFhirMapper observationFhirMapper;
    private final IGenericClient fhirClient;
    private final CurrentUserProvider currentUserProvider;

    public ObservationService(ObservationRepository observationRepository, ServiceRequestService serviceRequestService,
                               PatientRepository patientRepository, EncounterRepository encounterRepository,
                               ObservationFhirMapper observationFhirMapper, IGenericClient fhirClient,
                               CurrentUserProvider currentUserProvider) {
        this.observationRepository = observationRepository;
        this.serviceRequestService = serviceRequestService;
        this.patientRepository = patientRepository;
        this.encounterRepository = encounterRepository;
        this.observationFhirMapper = observationFhirMapper;
        this.fhirClient = fhirClient;
        this.currentUserProvider = currentUserProvider;
    }

    public ObservationResponse create(UUID serviceRequestId, ObservationRequest request) {
        boolean hasQuantity = request.valueQuantity() != null;
        boolean hasString = request.valueString() != null;
        if (hasQuantity == hasString) {
            throw new IllegalArgumentException("exactly one of valueQuantity or valueString must be set");
        }

        ServiceRequest serviceRequest = serviceRequestService.requireById(serviceRequestId);

        // ServiceRequest doesn't carry its own clinicId - it's derived
        // from the encounter it was ordered under, same as
        // ConditionService/ServiceRequestService.create.
        Encounter encounter = encounterRepository.findById(serviceRequest.getEncounterId())
                .orElseThrow(() -> new ug.minihie.common.NotFoundException(
                        "encounter not found: " + serviceRequest.getEncounterId()));
        currentUserProvider.requireClinic(encounter.getClinicId());

        Observation observation = new Observation(
                UUID.randomUUID(), serviceRequestId, request.valueQuantity(), request.valueUnit(),
                request.valueString(), request.status(), Instant.now());

        observation = observationRepository.save(observation);
        mirrorToFhir(observation, serviceRequest);

        // A final (or later corrected) result closes out the order it
        // answers - see V10__create_service_request_table.sql's comment on
        // the status column.
        if (observation.getStatus() != ObservationStatus.PRELIMINARY
                && serviceRequest.getStatus() != ServiceRequestStatus.COMPLETED) {
            serviceRequest.setStatus(ServiceRequestStatus.COMPLETED);
            serviceRequestService.save(serviceRequest);
        }

        return ObservationResponse.from(observation);
    }

    private void mirrorToFhir(Observation observation, ServiceRequest serviceRequest) {
        Patient patient = patientRepository.findById(serviceRequest.getPatientId()).orElse(null);
        if (patient == null || patient.getFhirId() == null || serviceRequest.getFhirId() == null) {
            log.warn("skipping FHIR mirror for observation {}: patient or service request has no fhirId", observation.getId());
            return;
        }
        try {
            org.hl7.fhir.r4.model.Observation fhirObservation =
                    observationFhirMapper.toFhir(observation, serviceRequest, patient.getFhirId(), serviceRequest.getFhirId());
            ca.uhn.fhir.rest.api.MethodOutcome outcome = fhirClient.create().resource(fhirObservation).execute();
            observation.setFhirId(outcome.getId().getIdPart());
            observationRepository.save(observation);
        } catch (Exception e) {
            log.warn("could not mirror observation {} to FHIR server: {}", observation.getId(), e.getMessage());
        }
    }
}
