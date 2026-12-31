-- A queued offline patient-contact edit that couldn't be applied because
-- the patient's version had already moved on by the time it synced -
-- see docs/DESIGN.md Stage 6. Sits in a human review queue until a records
-- officer accepts or rejects it, the same "don't guess, ask a person"
-- pattern as match_candidate in Stage 2.
CREATE TABLE sync_conflict (
    id CHAR(36) PRIMARY KEY,
    patient_id CHAR(36) NOT NULL,
    idempotency_key VARCHAR(100) NOT NULL,

    expected_version BIGINT NOT NULL,
    server_current_version BIGINT NOT NULL,

    requested_phone VARCHAR(32),
    requested_national_id VARCHAR(64),
    -- When the offline device actually made this edit, not when it synced
    -- - the two can be hours or days apart.
    client_recorded_at TIMESTAMP NOT NULL,

    status VARCHAR(32) NOT NULL,
    resolved_by VARCHAR(64),
    resolved_at TIMESTAMP NULL,
    accepted BOOLEAN NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_sync_conflict_patient FOREIGN KEY (patient_id) REFERENCES patient(id)
);
