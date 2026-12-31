package ug.minihie.sync;

import ug.minihie.patient.PatientSummary;

import java.time.Instant;
import java.util.UUID;

public record SyncConflictResponse(
        UUID id,
        UUID patientId,
        // The patient as it is on the server now, so a reviewer can compare
        // the current phone/national ID with what the offline device sent.
        PatientSummary patient,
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
    public static SyncConflictResponse from(SyncConflict conflict, PatientSummary patient) {
        return new SyncConflictResponse(
                conflict.getId(), conflict.getPatientId(), patient, conflict.getIdempotencyKey(),
                conflict.getExpectedVersion(), conflict.getServerCurrentVersion(),
                conflict.getRequestedPhone(), conflict.getRequestedNationalId(), conflict.getClientRecordedAt(),
                conflict.getStatus(), conflict.getResolvedBy(), conflict.getResolvedAt(), conflict.getAccepted());
    }
}
