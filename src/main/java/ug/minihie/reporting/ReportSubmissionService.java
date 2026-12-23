package ug.minihie.reporting;

import org.springframework.stereotype.Service;
import ug.minihie.audit.AuditLogService;
import ug.minihie.clinic.Clinic;
import ug.minihie.clinic.ClinicRepository;
import ug.minihie.common.NotFoundException;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class ReportSubmissionService {

    private final ReportGenerationService reportGenerationService;
    private final ClinicRepository clinicRepository;
    private final Dhis2Client dhis2Client;
    private final AuditLogService auditLogService;

    public ReportSubmissionService(ReportGenerationService reportGenerationService, ClinicRepository clinicRepository,
                                    Dhis2Client dhis2Client, AuditLogService auditLogService) {
        this.reportGenerationService = reportGenerationService;
        this.clinicRepository = clinicRepository;
        this.dhis2Client = dhis2Client;
        this.auditLogService = auditLogService;
    }

    // A failed submission - whether from missing config or DHIS2 itself
    // rejecting the payload - is a normal, expected outcome here, not an
    // application error: it's recorded on the report (status=FAILED,
    // submissionError set) and returned normally, the same way
    // PatientService.register returns a matchStatus instead of throwing
    // for an outcome that isn't really "wrong", just not "fully done".
    public MonthlyReportResponse submit(UUID reportId) {
        MonthlyReport report = reportGenerationService.requireById(reportId);
        Clinic clinic = clinicRepository.findById(report.getClinicId())
                .orElseThrow(() -> new NotFoundException("clinic not found: " + report.getClinicId()));

        List<MonthlyReportValue> values = reportGenerationService.valuesFor(reportId);
        Map<ReportIndicator, Long> valueMap = values.stream()
                .collect(Collectors.toMap(MonthlyReportValue::getIndicatorCode, MonthlyReportValue::getValue));

        try {
            if (clinic.getDhis2OrgUnitId() == null || clinic.getDhis2OrgUnitId().isBlank()) {
                throw new IllegalStateException("clinic " + clinic.getId() + " has no dhis2 org unit id configured");
            }
            dhis2Client.submitDataValueSet(clinic.getDhis2OrgUnitId(), report.getPeriod(), valueMap);
            report.setStatus(ReportStatus.SUBMITTED);
            report.setSubmittedAt(Instant.now());
            report.setSubmissionError(null);
        } catch (Exception e) {
            report.setStatus(ReportStatus.FAILED);
            report.setSubmissionError(e.getMessage());
        }

        reportGenerationService.save(report);
        auditLogService.record("SUBMIT_DHIS2_REPORT", null, "report " + reportId + " status " + report.getStatus());

        return MonthlyReportResponse.from(report, values);
    }
}
