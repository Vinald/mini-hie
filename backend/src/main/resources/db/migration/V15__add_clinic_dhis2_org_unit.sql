-- Nullable and unset for the demo clinics by default - there's no real
-- DHIS2 org unit for a made-up clinic until someone points this project at
-- an actual DHIS2 instance and fills this in by hand. See docs/DESIGN.md
-- Stage 5's "bring your own DHIS2 instance" decision.
ALTER TABLE clinic ADD COLUMN dhis2_org_unit_id VARCHAR(16) NULL;
