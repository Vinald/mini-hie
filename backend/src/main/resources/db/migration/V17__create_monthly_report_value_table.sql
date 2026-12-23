-- One line item per indicator within a MonthlyReport - mirrors the shape
-- of a DHIS2 dataValueSet (one dataValue per dataElement per orgUnit per
-- period), so building the submission payload in ReportSubmissionService
-- is close to a direct translation rather than a reshape.
CREATE TABLE monthly_report_value (
    id CHAR(36) PRIMARY KEY,
    report_id CHAR(36) NOT NULL,

    -- This project's own name for the indicator (e.g.
    -- "OUTPATIENT_ATTENDANCES") - see ReportIndicator. The DHIS2 data
    -- element UID it maps to is looked up from config at submission time,
    -- not stored here, since the same report could in principle be
    -- resubmitted against a different DHIS2 instance with different UIDs.
    indicator_code VARCHAR(64) NOT NULL,
    value BIGINT NOT NULL,

    CONSTRAINT fk_monthly_report_value_report FOREIGN KEY (report_id) REFERENCES monthly_report(id)
);

CREATE INDEX idx_monthly_report_value_report_id ON monthly_report_value(report_id);
