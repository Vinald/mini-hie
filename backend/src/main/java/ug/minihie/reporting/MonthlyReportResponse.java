package ug.minihie.reporting;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record MonthlyReportResponse(
        UUID id,
        UUID clinicId,
        String period,
        ReportStatus status,
        Instant generatedAt,
        Instant submittedAt,
        String submissionError,
        Map<ReportIndicator, Long> values
) {
    public static MonthlyReportResponse from(MonthlyReport report, List<MonthlyReportValue> values) {
        Map<ReportIndicator, Long> valueMap = values.stream()
                .collect(java.util.stream.Collectors.toMap(MonthlyReportValue::getIndicatorCode, MonthlyReportValue::getValue));

        return new MonthlyReportResponse(report.getId(), report.getClinicId(), report.getPeriod(), report.getStatus(),
                report.getGeneratedAt(), report.getSubmittedAt(), report.getSubmissionError(), valueMap);
    }
}
