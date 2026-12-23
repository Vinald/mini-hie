CREATE TABLE encounter (
    id CHAR(36) PRIMARY KEY,
    fhir_id VARCHAR(64),

    patient_id CHAR(36) NOT NULL,
    clinic_id CHAR(36) NOT NULL,

    -- FHIR EncounterStatus: planned, in-progress, finished, ...
    -- Stored as text for the same reason as patient.gender above.
    status VARCHAR(32) NOT NULL,

    -- FHIR EncounterClass: ambulatory, emergency, inpatient, ...
    encounter_class VARCHAR(32) NOT NULL,

    started_at TIMESTAMP NOT NULL,
    ended_at TIMESTAMP NULL,

    -- Free text for now. Becomes a coded Condition in Stage 3 - this field
    -- stays as a human-readable note even after that, since a coded
    -- diagnosis and "why the patient said they came in" aren't always
    -- the same thing.
    reason_text VARCHAR(500),

    CONSTRAINT fk_encounter_patient FOREIGN KEY (patient_id) REFERENCES patient(id),
    CONSTRAINT fk_encounter_clinic FOREIGN KEY (clinic_id) REFERENCES clinic(id)
);

CREATE INDEX idx_encounter_patient_id ON encounter(patient_id);
