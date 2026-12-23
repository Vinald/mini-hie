CREATE TABLE patient (
    id CHAR(36) PRIMARY KEY,

    -- Null until this patient has also been created as a FHIR Patient
    -- resource on the HAPI server; we store HAPI's resource id here once
    -- that happens so we can look the FHIR resource back up later.
    fhir_id VARCHAR(64),

    given_name VARCHAR(255) NOT NULL,
    family_name VARCHAR(255) NOT NULL,
    birth_date DATE NOT NULL,

    -- Mirrors FHIR's AdministrativeGender value set: male, female, other,
    -- unknown. Stored as plain text rather than a MySQL ENUM so adding a
    -- value later doesn't require a migration that rewrites the column.
    gender VARCHAR(16) NOT NULL,

    -- Both nullable on purpose: national IDs are often missing, and this
    -- is exactly the gap Stage 2's patient matching has to work around.
    national_id VARCHAR(64),
    phone VARCHAR(32),

    clinic_id CHAR(36) NOT NULL,
    -- MySQL requires a timezone-less type here; the app always writes UTC
    -- instants, so wall-clock timezone ambiguity doesn't come up.
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_patient_clinic FOREIGN KEY (clinic_id) REFERENCES clinic(id)
);

-- Supports Stage 2's "blocking" step: narrowing match candidates by family
-- name before doing any expensive similarity scoring.
CREATE INDEX idx_patient_family_name ON patient(family_name);
