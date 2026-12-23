package ug.minihie.reporting;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.UUID;

@Entity
@Table(name = "monthly_report_value")
public class MonthlyReportValue {

    @Id
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID id;

    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID reportId;

    @Enumerated(EnumType.STRING)
    private ReportIndicator indicatorCode;

    private long value;

    protected MonthlyReportValue() {
        // required by JPA
    }

    public MonthlyReportValue(UUID id, UUID reportId, ReportIndicator indicatorCode, long value) {
        this.id = id;
        this.reportId = reportId;
        this.indicatorCode = indicatorCode;
        this.value = value;
    }

    public UUID getId() {
        return id;
    }

    public UUID getReportId() {
        return reportId;
    }

    public ReportIndicator getIndicatorCode() {
        return indicatorCode;
    }

    public long getValue() {
        return value;
    }
}
