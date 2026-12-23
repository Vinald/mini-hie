package ug.minihie.labs;

import java.time.Instant;
import java.util.UUID;

public record ObservationResponse(
        UUID id,
        String fhirId,
        UUID serviceRequestId,
        Double valueQuantity,
        String valueUnit,
        String valueString,
        ObservationStatus status,
        Instant resultedAt
) {
    public static ObservationResponse from(Observation observation) {
        return new ObservationResponse(
                observation.getId(),
                observation.getFhirId(),
                observation.getServiceRequestId(),
                observation.getValueQuantity(),
                observation.getValueUnit(),
                observation.getValueString(),
                observation.getStatus(),
                observation.getResultedAt());
    }
}
