package ug.minihie.fhir;

import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.Coding;
import org.hl7.fhir.r4.model.Reference;
import org.springframework.stereotype.Component;
import ug.minihie.labs.ServiceRequest;
import ug.minihie.labs.ServiceRequestStatus;

import java.util.Date;

@Component
public class ServiceRequestFhirMapper {

    private static final String LOINC_SYSTEM = "http://loinc.org";

    public org.hl7.fhir.r4.model.ServiceRequest toFhir(ServiceRequest serviceRequest, String patientFhirId,
                                                          String encounterFhirId) {
        org.hl7.fhir.r4.model.ServiceRequest fhirServiceRequest = new org.hl7.fhir.r4.model.ServiceRequest();

        fhirServiceRequest.setStatus(toFhirStatus(serviceRequest.getStatus()));
        fhirServiceRequest.setIntent(org.hl7.fhir.r4.model.ServiceRequest.ServiceRequestIntent.ORDER);
        fhirServiceRequest.setSubject(new Reference("Patient/" + patientFhirId));
        if (encounterFhirId != null) {
            fhirServiceRequest.setEncounter(new Reference("Encounter/" + encounterFhirId));
        }

        fhirServiceRequest.setCode(new CodeableConcept()
                .addCoding(new Coding(LOINC_SYSTEM, serviceRequest.getLoincCode(), serviceRequest.getLoincDisplay())));

        fhirServiceRequest.setAuthoredOn(Date.from(serviceRequest.getOrderedAt()));

        return fhirServiceRequest;
    }

    private org.hl7.fhir.r4.model.ServiceRequest.ServiceRequestStatus toFhirStatus(ServiceRequestStatus status) {
        return switch (status) {
            case DRAFT -> org.hl7.fhir.r4.model.ServiceRequest.ServiceRequestStatus.DRAFT;
            case ACTIVE -> org.hl7.fhir.r4.model.ServiceRequest.ServiceRequestStatus.ACTIVE;
            case COMPLETED -> org.hl7.fhir.r4.model.ServiceRequest.ServiceRequestStatus.COMPLETED;
        };
    }
}
