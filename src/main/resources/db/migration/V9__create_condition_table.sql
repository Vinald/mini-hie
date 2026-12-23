-- A coded diagnosis recorded during an encounter. icd_code/icd_display are
-- copied from icd_code at creation time rather than just storing a foreign
-- key, so a diagnosis recorded today keeps the display text it was given
-- even if icd_code's seed data is edited later - the same reasoning
-- clinical records generally use for "what was actually said at the time".
CREATE TABLE condition_record (
    id CHAR(36) PRIMARY KEY,
    fhir_id VARCHAR(64),

    encounter_id CHAR(36) NOT NULL,
    patient_id CHAR(36) NOT NULL,

    icd_code VARCHAR(16) NOT NULL,
    icd_display VARCHAR(255) NOT NULL,

    recorded_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_condition_encounter FOREIGN KEY (encounter_id) REFERENCES encounter(id),
    CONSTRAINT fk_condition_patient FOREIGN KEY (patient_id) REFERENCES patient(id)
);

CREATE INDEX idx_condition_patient_id ON condition_record(patient_id);
