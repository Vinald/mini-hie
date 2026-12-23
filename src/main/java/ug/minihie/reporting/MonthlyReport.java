package ug.minihie.reporting;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

// One clinic's aggregate numbers for one month - see
// V16__create_monthly_report_table.sql. Generating this (reading our own
// data) and submitting it (sending to DHIS2) are two separate steps, which
// is why status/submittedAt/submissionError exist as mutable fields on an
// otherwise immutable-looking record.
@Entity
@Table(name = "monthly_report")
public class MonthlyReport {

    @Id
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID id;

    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID clinicId;

    private String period;

    @Enumerated(EnumType.STRING)
    private ReportStatus status;

    private Instant generatedAt;
    private Instant submittedAt;
    private String submissionError;

    protected MonthlyReport() {
        // required by JPA
    }

    public MonthlyReport(UUID id, UUID clinicId, String period, Instant generatedAt) {
        this.id = id;
        this.clinicId = clinicId;
        this.period = period;
        this.status = ReportStatus.DRAFT;
        this.generatedAt = generatedAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getClinicId() {
        return clinicId;
    }

    public String getPeriod() {
        return period;
    }

    public ReportStatus getStatus() {
        return status;
    }

    public void setStatus(ReportStatus status) {
        this.status = status;
    }

    public Instant getGeneratedAt() {
        return generatedAt;
    }

    public Instant getSubmittedAt() {
        return submittedAt;
    }

    public void setSubmittedAt(Instant submittedAt) {
        this.submittedAt = submittedAt;
    }

    public String getSubmissionError() {
        return submissionError;
    }

    public void setSubmissionError(String submissionError) {
        this.submissionError = submissionError;
    }
}
