-- One row per clinic per reporting period (e.g. "2026-12") - see
-- docs/DESIGN.md Stage 5. Generating a report is a separate step from
-- submitting it (status starts DRAFT, moves to SUBMITTED or FAILED only
-- after a real attempt to send it to DHIS2), so a clinic can review the
-- numbers before anything leaves this system.
CREATE TABLE monthly_report (
    id CHAR(36) PRIMARY KEY,
    clinic_id CHAR(36) NOT NULL,

    -- Stored as plain text ("2026-12") rather than a date, since a
    -- reporting period is a month, not a specific day - DHIS2 itself uses
    -- the same "yyyyMM" convention for monthly periods.
    period VARCHAR(7) NOT NULL,

    status VARCHAR(32) NOT NULL,
    generated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    submitted_at TIMESTAMP NULL,
    submission_error VARCHAR(500),

    CONSTRAINT fk_monthly_report_clinic FOREIGN KEY (clinic_id) REFERENCES clinic(id),
    -- One report per clinic per period - regenerating overwrites the
    -- existing draft rather than creating a duplicate.
    CONSTRAINT uq_monthly_report_clinic_period UNIQUE (clinic_id, period)
);
