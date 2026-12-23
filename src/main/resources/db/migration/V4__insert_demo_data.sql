-- Demo data for local development and manual testing - not meant to be
-- realistic in volume, just enough to exercise every table and to set up
-- the scenario Stage 2 (patient matching) will need: the same real person
-- registered slightly differently at two different clinics.

INSERT INTO clinic (id, name) VALUES
    ('11111111-1111-1111-1111-111111111111', 'Kampala Central Clinic'),
    ('22222222-2222-2222-2222-222222222222', 'Entebbe Road Clinic');

-- Three distinct patients, plus a fourth ("Amina Okelo") who is deliberately
-- the same person as patient 1 ("Amina Okello") but registered at the other
-- clinic with a misspelled family name, no national ID, and a different
-- phone - exactly the kind of pair Stage 2's matcher has to catch.
INSERT INTO patient (id, fhir_id, given_name, family_name, birth_date, gender, national_id, phone, clinic_id, created_at) VALUES
    ('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaa1', NULL, 'Amina', 'Okello', '1990-04-12', 'FEMALE', 'UG-NID-10021', '+256700111222', '11111111-1111-1111-1111-111111111111', '2026-01-10 09:00:00'),
    ('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaa2', NULL, 'Amina', 'Okelo',  '1990-04-12', 'FEMALE', NULL,           '+256700111999', '22222222-2222-2222-2222-222222222222', '2026-03-02 14:30:00'),
    ('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaa3', NULL, 'Brian', 'Mugisha', '1985-11-02', 'MALE',   'UG-NID-20044', '+256701222333', '11111111-1111-1111-1111-111111111111', '2026-01-15 11:15:00'),
    ('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaa4', NULL, 'Grace', 'Nakato',  '2001-07-23', 'FEMALE', NULL,           '+256702333444', '22222222-2222-2222-2222-222222222222', '2026-02-20 08:45:00');

-- status/encounter_class use the Java enum's name (EncounterStatus,
-- EncounterClass), not the raw FHIR code - EncounterFhirMapper does that
-- translation only when talking to the HAPI server, not in the DB.
INSERT INTO encounter (id, fhir_id, patient_id, clinic_id, status, encounter_class, started_at, ended_at, reason_text) VALUES
    ('bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbb1', NULL, 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaa1', '11111111-1111-1111-1111-111111111111', 'FINISHED',    'AMBULATORY', '2026-01-10 09:05:00', '2026-01-10 09:40:00', 'Routine antenatal checkup'),
    ('bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbb2', NULL, 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaa2', '22222222-2222-2222-2222-222222222222', 'FINISHED',    'AMBULATORY', '2026-03-02 14:35:00', '2026-03-02 15:00:00', 'Fever and headache'),
    ('bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbb3', NULL, 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaa3', '11111111-1111-1111-1111-111111111111', 'FINISHED',    'EMERGENCY',  '2026-01-15 11:20:00', '2026-01-15 13:00:00', 'Road traffic injury, leg laceration'),
    ('bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbb4', NULL, 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaa4', '22222222-2222-2222-2222-222222222222', 'IN_PROGRESS', 'AMBULATORY', '2026-02-20 08:50:00', NULL,                  'Persistent cough');
