package ug.minihie.fhir;

import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.Coding;
import org.hl7.fhir.r4.model.Quantity;
import org.hl7.fhir.r4.model.Reference;
import org.hl7.fhir.r4.model.StringType;
import org.springframework.stereotype.Component;
import ug.minihie.labs.Observation;
import ug.minihie.labs.ObservationStatus;
import ug.minihie.labs.ServiceRequest;

import java.util.Date;

@Component
public class ObservationFhirMapper {

    private static final String LOINC_SYSTEM = "http://loinc.org";

    // The order's LOINC code/display is reused as the Observation's own
    // code - a result is always "the answer to a specific ordered test",
    // so it carries the same code as what it's answering.
    public org.hl7.fhir.r4.model.Observation toFhir(Observation observation, ServiceRequest serviceRequest,
                                                        String patientFhirId, String serviceRequestFhirId) {
        org.hl7.fhir.r4.model.Observation fhirObservation = new org.hl7.fhir.r4.model.Observation();

        fhirObservation.setStatus(toFhirStatus(observation.getStatus()));
        fhirObservation.setSubject(new Reference("Patient/" + patientFhirId));
        fhirObservation.addBasedOn(new Reference("ServiceRequest/" + serviceRequestFhirId));

        fhirObservation.setCode(new CodeableConcept()
                .addCoding(new Coding(LOINC_SYSTEM, serviceRequest.getLoincCode(), serviceRequest.getLoincDisplay())));

        if (observation.getValueQuantity() != null) {
            fhirObservation.setValue(new Quantity().setValue(observation.getValueQuantity()).setUnit(observation.getValueUnit()));
        } else {
            fhirObservation.setValue(new StringType(observation.getValueString()));
        }

        fhirObservation.setIssued(Date.from(observation.getResultedAt()));

        return fhirObservation;
    }

    private org.hl7.fhir.r4.model.Observation.ObservationStatus toFhirStatus(ObservationStatus status) {
        return switch (status) {
            case PRELIMINARY -> org.hl7.fhir.r4.model.Observation.ObservationStatus.PRELIMINARY;
            case FINAL -> org.hl7.fhir.r4.model.Observation.ObservationStatus.FINAL;
            case CORRECTED -> org.hl7.fhir.r4.model.Observation.ObservationStatus.CORRECTED;
        };
    }
}
