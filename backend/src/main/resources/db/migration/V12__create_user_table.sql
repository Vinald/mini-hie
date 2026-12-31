-- Real accounts for Stage 4's JWT login, rather than a trusted header -
-- see docs/DESIGN.md Stage 4. clinic_id is null for roles not tied to one
-- clinic (RECORDS_OFFICER, ADMIN); a CLINICIAN always belongs to exactly
-- one clinic, which is what lets PatientService enforce "a clinician can
-- only act as their own clinic".
CREATE TABLE app_user (
    id CHAR(36) PRIMARY KEY,
    username VARCHAR(64) NOT NULL UNIQUE,

    -- BCrypt, never the plaintext password - see SecurityConfig's
    -- PasswordEncoder bean.
    password_hash VARCHAR(100) NOT NULL,

    role VARCHAR(32) NOT NULL,
    clinic_id CHAR(36),

    CONSTRAINT fk_user_clinic FOREIGN KEY (clinic_id) REFERENCES clinic(id)
);

-- Demo accounts, all with password "password123" - fine for a personal
-- learning project, never do this in anything real. One clinician per
-- demo clinic, one records officer, one admin.
INSERT INTO app_user (id, username, password_hash, role, clinic_id) VALUES
    ('cccccccc-0001-0001-0001-000000000001', 'clinician.kampala', '$2a$10$2QirKAk48z0LGS8XmfJ5/uZiWWQJnMGzqjInRVTL2ETzErD5JsPR.', 'CLINICIAN', '11111111-1111-1111-1111-111111111111'),
    ('cccccccc-0001-0001-0001-000000000002', 'clinician.entebbe', '$2a$10$BeQt2mS4qAHrrT1OWeoltOE1qtXhS/9Xn4Zk9tXhT7yyFHLQIZDVK', 'CLINICIAN', '22222222-2222-2222-2222-222222222222'),
    ('cccccccc-0001-0001-0001-000000000003', 'records.officer', '$2a$10$G/tLUA0DS1fROLRJ7Xbh0eS.CYE0Zv5Jo53.H1Rke/sNojzY9E6mW', 'RECORDS_OFFICER', NULL),
    ('cccccccc-0001-0001-0001-000000000004', 'admin', '$2a$10$Ay/gKmVMoq5Vv0E/7WxfTuOq1YZU.scC.gL6MT1/PXRZsfhJj7Cvy', 'ADMIN', NULL);
