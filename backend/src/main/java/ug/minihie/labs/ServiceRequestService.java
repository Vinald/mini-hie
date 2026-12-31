package ug.minihie.labs;

import ca.uhn.fhir.rest.client.api.IGenericClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import ug.minihie.coding.LoincCode;
import ug.minihie.coding.LoincCodeRepository;
import ug.minihie.common.NotFoundException;
import ug.minihie.encounter.Encounter;
import ug.minihie.encounter.EncounterRepository;
import ug.minihie.fhir.ServiceRequestFhirMapper;
import ug.minihie.patient.Patient;
import ug.minihie.patient.PatientRepository;
import ug.minihie.security.CurrentUserProvider;
import ug.minihie.security.PatientAccessGuard;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class ServiceRequestService {

    private static final Logger log = LoggerFactory.getLogger(ServiceRequestService.class);

    private final ServiceRequestRepository serviceRequestRepository;
    private final ObservationRepository observationRepository;
    private final EncounterRepository encounterRepository;
    private final PatientRepository patientRepository;
    private final LoincCodeRepository loincCodeRepository;
    private final ServiceRequestFhirMapper serviceRequestFhirMapper;
    private final IGenericClient fhirClient;
    private final CurrentUserProvider currentUserProvider;
    private final PatientAccessGuard patientAccessGuard;

    public ServiceRequestService(ServiceRequestRepository serviceRequestRepository, ObservationRepository observationRepository,
                                  EncounterRepository encounterRepository,
                                  PatientRepository patientRepository, LoincCodeRepository loincCodeRepository,
                                  ServiceRequestFhirMapper serviceRequestFhirMapper, IGenericClient fhirClient,
                                  CurrentUserProvider currentUserProvider, PatientAccessGuard patientAccessGuard) {
        this.serviceRequestRepository = serviceRequestRepository;
        this.observationRepository = observationRepository;
        this.encounterRepository = encounterRepository;
        this.patientRepository = patientRepository;
        this.loincCodeRepository = loincCodeRepository;
        this.serviceRequestFhirMapper = serviceRequestFhirMapper;
        this.fhirClient = fhirClient;
        this.currentUserProvider = currentUserProvider;
        this.patientAccessGuard = patientAccessGuard;
    }

    public ServiceRequestResponse create(UUID encounterId, ServiceRequestRequest request) {
        Encounter encounter = encounterRepository.findById(encounterId)
                .orElseThrow(() -> new NotFoundException("encounter not found: " + encounterId));

        // Same clinic-match reasoning as ConditionService.create - a lab
        // order is placed at the encounter's clinic.
        currentUserProvider.requireClinic(encounter.getClinicId());

        LoincCode loincCode = loincCodeRepository.findById(request.loincCode())
                .orElseThrow(() -> new NotFoundException("loinc code not found: " + request.loincCode()));

        ServiceRequest serviceRequest = new ServiceRequest(
                UUID.randomUUID(), encounterId, encounter.getPatientId(),
                loincCode.getCode(), loincCode.getDisplay(), Instant.now());

        serviceRequest = serviceRequestRepository.save(serviceRequest);
        mirrorToFhir(serviceRequest, encounter);

        return ServiceRequestResponse.from(serviceRequest);
    }

    public ServiceRequestResponse getById(UUID id) {
        ServiceRequest serviceRequest = requireById(id);
        Patient patient = patientRepository.findById(serviceRequest.getPatientId())
                .orElseThrow(() -> new NotFoundException("patient not found: " + serviceRequest.getPatientId()));

        // Lab orders are part of the patient's shared history - same
        // consent rule as PatientService.getById.
        patientAccessGuard.assertCanView(patient.getId(), patient.getClinicId(), "VIEW_SERVICE_REQUEST");
        return ServiceRequestResponse.from(serviceRequest);
    }

    // A patient's lab history: every order with its results attached.
    // Same consent rule as diagnoses (ConditionService.listByPatient).
    public List<LabHistoryEntry> listByPatient(UUID patientId) {
        Patient patient = patientRepository.findById(patientId)
                .orElseThrow(() -> new NotFoundException("patient not found: " + patientId));
        patientAccessGuard.assertCanView(patientId, patient.getClinicId(), "VIEW_LAB_HISTORY");

        List<ServiceRequest> orders = serviceRequestRepository.findByPatientIdOrderByOrderedAtAsc(patientId);
        Map<UUID, List<ObservationResponse>> resultsByOrder = observationRepository
                .findByServiceRequestIdInOrderByResultedAtAsc(orders.stream().map(ServiceRequest::getId).toList())
                .stream()
                .collect(Collectors.groupingBy(Observation::getServiceRequestId,
                        Collectors.mapping(ObservationResponse::from, Collectors.toList())));

        return orders.stream()
                .map(order -> new LabHistoryEntry(ServiceRequestResponse.from(order),
                        resultsByOrder.getOrDefault(order.getId(), List.of())))
                .toList();
    }

    ServiceRequest requireById(UUID id) {
        return serviceRequestRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("service request not found: " + id));
    }

    void save(ServiceRequest serviceRequest) {
        serviceRequestRepository.save(serviceRequest);
    }

    private void mirrorToFhir(ServiceRequest serviceRequest, Encounter encounter) {
        Patient patient = patientRepository.findById(serviceRequest.getPatientId()).orElse(null);
        if (patient == null || patient.getFhirId() == null) {
            log.warn("skipping FHIR mirror for service request {}: patient has no fhirId", serviceRequest.getId());
            return;
        }
        try {
            org.hl7.fhir.r4.model.ServiceRequest fhirServiceRequest =
                    serviceRequestFhirMapper.toFhir(serviceRequest, patient.getFhirId(), encounter.getFhirId());
            ca.uhn.fhir.rest.api.MethodOutcome outcome = fhirClient.create().resource(fhirServiceRequest).execute();
            serviceRequest.setFhirId(outcome.getId().getIdPart());
            serviceRequestRepository.save(serviceRequest);
        } catch (Exception e) {
            log.warn("could not mirror service request {} to FHIR server: {}", serviceRequest.getId(), e.getMessage());
        }
    }
}
