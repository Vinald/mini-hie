-- Who did what, when - see docs/DESIGN.md Stage 4. Deliberately denormalized
-- (username/role copied in rather than a foreign key to app_user) so a log
-- entry stays readable even if the user account is later changed or
-- removed - an audit trail that breaks when its subject is edited defeats
-- the point of having one.
CREATE TABLE audit_log (
    id CHAR(36) PRIMARY KEY,
    occurred_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    username VARCHAR(64) NOT NULL,
    role VARCHAR(32) NOT NULL,

    action VARCHAR(64) NOT NULL,
    patient_id CHAR(36),
    details VARCHAR(500)
);

CREATE INDEX idx_audit_log_patient_id ON audit_log(patient_id);
