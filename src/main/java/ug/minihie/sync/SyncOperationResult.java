package ug.minihie.sync;

import java.util.UUID;

public record SyncOperationResult(String idempotencyKey, SyncOperationOutcome outcome, UUID resultId, String message) {
}
