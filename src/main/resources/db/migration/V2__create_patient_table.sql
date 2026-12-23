CREATE TABLE patient (
    id UUID PRIMARY KEY,

    -- Null until this patient has also been created as a FHIR Patient
    -- resource on the HAPI server; we store HAPI's resource id here once
    -- that happens so we can look the FHIR resource back up later.
    fhir_id VARCHAR(64),

    given_name VARCHAR(255) NOT NULL,
    family_name VARCHAR(255) NOT NULL,
    birth_date DATE NOT NULL,

    -- Mirrors FHIR's AdministrativeGender value set: male, female, other,
    -- unknown. Stored as plain text rather than a Postgres ENUM so adding
    -- a value later doesn't require a migration that rewrites the type.
    gender VARCHAR(16) NOT NULL,

    -- Both nullable on purpose: national IDs are often missing, and this
    -- is exactly the gap Stage 2's patient matching has to work around.
    national_id VARCHAR(64),
    phone VARCHAR(32),

    clinic_id UUID NOT NULL REFERENCES clinic(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- Supports Stage 2's "blocking" step: narrowing match candidates by family
-- name before doing any expensive similarity scoring.
CREATE INDEX idx_patient_family_name ON patient(family_name);
