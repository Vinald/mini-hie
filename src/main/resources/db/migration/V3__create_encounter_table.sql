CREATE TABLE encounter (
    id UUID PRIMARY KEY,
    fhir_id VARCHAR(64),

    patient_id UUID NOT NULL REFERENCES patient(id),
    clinic_id UUID NOT NULL REFERENCES clinic(id),

    -- FHIR EncounterStatus: planned, in-progress, finished, ...
    -- Stored as text for the same reason as patient.gender above.
    status VARCHAR(32) NOT NULL,

    -- FHIR EncounterClass: ambulatory, emergency, inpatient, ...
    encounter_class VARCHAR(32) NOT NULL,

    started_at TIMESTAMPTZ NOT NULL,
    ended_at TIMESTAMPTZ,

    -- Free text for now. Becomes a coded Condition in Stage 3 - this field
    -- stays as a human-readable note even after that, since a coded
    -- diagnosis and "why the patient said they came in" aren't always
    -- the same thing.
    reason_text VARCHAR(500)
);

CREATE INDEX idx_encounter_patient_id ON encounter(patient_id);
