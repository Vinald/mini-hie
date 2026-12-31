package ug.minihie.reporting;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

// Generating and submitting reports is a records-office/admin function,
// not clinical work - same role split as Stage 2's match review. See
// docs/DESIGN.md Stage 5.
@PreAuthorize("hasAnyRole('RECORDS_OFFICER', 'ADMIN')")
@RestController
public class ReportController {

    private final ReportGenerationService reportGenerationService;
    private final ReportSubmissionService reportSubmissionService;

    public ReportController(ReportGenerationService reportGenerationService, ReportSubmissionService reportSubmissionService) {
        this.reportGenerationService = reportGenerationService;
        this.reportSubmissionService = reportSubmissionService;
    }

    @PostMapping("/clinics/{clinicId}/reports")
    public MonthlyReportResponse generate(@PathVariable UUID clinicId, @RequestParam String period) {
        return reportGenerationService.generate(clinicId, period);
    }

    @GetMapping("/clinics/{clinicId}/reports")
    public MonthlyReportResponse getByClinicAndPeriod(@PathVariable UUID clinicId, @RequestParam String period) {
        return reportGenerationService.getByClinicAndPeriod(clinicId, period);
    }

    @GetMapping("/reports/{id}")
    public MonthlyReportResponse getById(@PathVariable UUID id) {
        return reportGenerationService.getById(id);
    }

    @PostMapping("/reports/{id}/submit")
    public MonthlyReportResponse submit(@PathVariable UUID id) {
        return reportSubmissionService.submit(id);
    }
}
