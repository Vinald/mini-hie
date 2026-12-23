package ug.minihie.sync;

import java.time.Instant;
import java.util.UUID;

public record SyncConflictResponse(
        UUID id,
        UUID patientId,
        String idempotencyKey,
        long expectedVersion,
        long serverCurrentVersion,
        String requestedPhone,
        String requestedNationalId,
        Instant clientRecordedAt,
        SyncConflictStatus status,
        String resolvedBy,
        Instant resolvedAt,
        Boolean accepted
) {
    public static SyncConflictResponse from(SyncConflict conflict) {
        return new SyncConflictResponse(
                conflict.getId(), conflict.getPatientId(), conflict.getIdempotencyKey(),
                conflict.getExpectedVersion(), conflict.getServerCurrentVersion(),
                conflict.getRequestedPhone(), conflict.getRequestedNationalId(), conflict.getClientRecordedAt(),
                conflict.getStatus(), conflict.getResolvedBy(), conflict.getResolvedAt(), conflict.getAccepted());
    }
}
