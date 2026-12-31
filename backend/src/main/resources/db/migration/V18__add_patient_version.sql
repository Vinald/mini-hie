-- Optimistic concurrency for the one editable field set Stage 6 adds
-- (phone/nationalId via PATCH /patients/{id}) - see docs/DESIGN.md Stage 6
-- for why an edit path had to exist before "conflict handling" meant
-- anything. Hibernate's @Version bumps this automatically on every save;
-- the app never sets it directly.
ALTER TABLE patient ADD COLUMN version BIGINT NOT NULL DEFAULT 0;
