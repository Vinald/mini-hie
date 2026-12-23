package ug.minihie.condition;

import java.time.Instant;
import java.util.UUID;

public record ConditionResponse(
        UUID id,
        String fhirId,
        UUID encounterId,
        UUID patientId,
        String icdCode,
        String icdDisplay,
        Instant recordedAt
) {
    public static ConditionResponse from(Condition condition) {
        return new ConditionResponse(
                condition.getId(),
                condition.getFhirId(),
                condition.getEncounterId(),
                condition.getPatientId(),
                condition.getIcdCode(),
                condition.getIcdDisplay(),
                condition.getRecordedAt());
    }
}
