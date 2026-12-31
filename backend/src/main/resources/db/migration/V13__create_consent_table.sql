-- A patient's consent for a specific clinic to see their history recorded
-- elsewhere - see docs/DESIGN.md Stage 4. Never deleted, only revoked (a
-- revoked_at timestamp), so there's a permanent record of what was granted
-- and when - the same append-only reasoning as patient.merged_into_id.
CREATE TABLE consent (
    id CHAR(36) PRIMARY KEY,
    patient_id CHAR(36) NOT NULL,
    clinic_id CHAR(36) NOT NULL,

    granted_by VARCHAR(64) NOT NULL,
    granted_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    revoked_at TIMESTAMP NULL,

    CONSTRAINT fk_consent_patient FOREIGN KEY (patient_id) REFERENCES patient(id),
    CONSTRAINT fk_consent_clinic FOREIGN KEY (clinic_id) REFERENCES clinic(id)
);

CREATE INDEX idx_consent_patient_clinic ON consent(patient_id, clinic_id);
