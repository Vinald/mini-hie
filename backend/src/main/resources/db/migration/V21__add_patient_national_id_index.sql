-- Backs PatientMatcher's national ID fast path (see docs/DESIGN.md
-- Stage 2), so an exact national ID lookup is an index hit rather than a
-- scan of every patient row.
CREATE INDEX idx_patient_national_id ON patient(national_id);
