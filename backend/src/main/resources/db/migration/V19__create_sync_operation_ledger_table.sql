-- One row per operation a client has ever submitted through
-- POST /sync/batches, keyed by the idempotency key the offline device
-- generated when it first queued the operation (not when it finally syncs
-- it) - see docs/DESIGN.md Stage 6. Resubmitting the same batch after a
-- dropped connection looks up this table first and skips anything already
-- applied, instead of creating the same encounter twice.
CREATE TABLE sync_operation_ledger (
    id CHAR(36) PRIMARY KEY,
    idempotency_key VARCHAR(100) NOT NULL UNIQUE,

    operation_type VARCHAR(32) NOT NULL,
    status VARCHAR(32) NOT NULL,
    result_entity_id CHAR(36),
    applied_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
