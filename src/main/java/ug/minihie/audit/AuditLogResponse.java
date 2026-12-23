package ug.minihie.audit;

import java.time.Instant;
import java.util.UUID;

public record AuditLogResponse(
        UUID id,
        Instant occurredAt,
        String username,
        String role,
        String action,
        UUID patientId,
        String details
) {
    public static AuditLogResponse from(AuditLog log) {
        return new AuditLogResponse(log.getId(), log.getOccurredAt(), log.getUsername(),
                log.getRole(), log.getAction(), log.getPatientId(), log.getDetails());
    }
}
