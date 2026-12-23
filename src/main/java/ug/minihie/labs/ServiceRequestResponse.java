package ug.minihie.labs;

import java.time.Instant;
import java.util.UUID;

public record ServiceRequestResponse(
        UUID id,
        String fhirId,
        UUID encounterId,
        UUID patientId,
        String loincCode,
        String loincDisplay,
        ServiceRequestStatus status,
        Instant orderedAt
) {
    public static ServiceRequestResponse from(ServiceRequest serviceRequest) {
        return new ServiceRequestResponse(
                serviceRequest.getId(),
                serviceRequest.getFhirId(),
                serviceRequest.getEncounterId(),
                serviceRequest.getPatientId(),
                serviceRequest.getLoincCode(),
                serviceRequest.getLoincDisplay(),
                serviceRequest.getStatus(),
                serviceRequest.getOrderedAt());
    }
}
