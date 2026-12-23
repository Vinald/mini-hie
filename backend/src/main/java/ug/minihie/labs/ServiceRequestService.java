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

import java.time.Instant;
import java.util.UUID;

@Service
public class ServiceRequestService {

    private static final Logger log = LoggerFactory.getLogger(ServiceRequestService.class);

    private final ServiceRequestRepository serviceRequestRepository;
    private final EncounterRepository encounterRepository;
    private final PatientRepository patientRepository;
    private final LoincCodeRepository loincCodeRepository;
    private final ServiceRequestFhirMapper serviceRequestFhirMapper;
    private final IGenericClient fhirClient;
    private final CurrentUserProvider currentUserProvider;

    public ServiceRequestService(ServiceRequestRepository serviceRequestRepository, EncounterRepository encounterRepository,
                                  PatientRepository patientRepository, LoincCodeRepository loincCodeRepository,
                                  ServiceRequestFhirMapper serviceRequestFhirMapper, IGenericClient fhirClient,
                                  CurrentUserProvider currentUserProvider) {
        this.serviceRequestRepository = serviceRequestRepository;
        this.encounterRepository = encounterRepository;
        this.patientRepository = patientRepository;
        this.loincCodeRepository = loincCodeRepository;
        this.serviceRequestFhirMapper = serviceRequestFhirMapper;
        this.fhirClient = fhirClient;
        this.currentUserProvider = currentUserProvider;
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
        return ServiceRequestResponse.from(requireById(id));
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
