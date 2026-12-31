-- Supports Stage 2's "possible match" human review queue - see
-- docs/DESIGN.md. Each row is one scored comparison between two patients
-- that the matcher wasn't confident enough to auto-merge.
CREATE TABLE match_candidate (
    id CHAR(36) PRIMARY KEY,
    patient_a_id CHAR(36) NOT NULL,
    patient_b_id CHAR(36) NOT NULL,

    score DECIMAL(4,3) NOT NULL,

    -- Per-field similarity scores as plain text (e.g.
    -- "familyName=0.92,givenName=0.85,birthDate=1.00,gender=1.00,phone=0.00"),
    -- kept for debugging the matcher and for tuning thresholds later -
    -- not parsed back by the app itself.
    score_breakdown VARCHAR(500),

    status VARCHAR(32) NOT NULL,
    reviewed_by VARCHAR(255),
    reviewed_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_match_candidate_patient_a FOREIGN KEY (patient_a_id) REFERENCES patient(id),
    CONSTRAINT fk_match_candidate_patient_b FOREIGN KEY (patient_b_id) REFERENCES patient(id)
);

-- Lets a confirmed match point from the losing record to the surviving
-- one, without ever hard-deleting a patient row - audit trail matters here
-- and this foreshadows Stage 4's access/audit work.
ALTER TABLE patient ADD COLUMN merged_into_id CHAR(36) NULL;
ALTER TABLE patient ADD CONSTRAINT fk_patient_merged_into FOREIGN KEY (merged_into_id) REFERENCES patient(id);

-- Supports blocking by exact birth date, alongside the existing
-- family-name index, before running expensive similarity scoring.
CREATE INDEX idx_patient_birth_date ON patient(birth_date);
