package ug.minihie.reporting;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ug.minihie.audit.AuditLogService;
import ug.minihie.clinic.ClinicRepository;
import ug.minihie.common.NotFoundException;
import ug.minihie.condition.ConditionRepository;
import ug.minihie.encounter.EncounterRepository;
import ug.minihie.labs.ServiceRequestRepository;

import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

@Service
public class ReportGenerationService {

    // The three ICD-10 codes this project treats as "malaria confirmed" -
    // see docs/DESIGN.md Stage 5 and V7__create_icd_code_table.sql's seeded
    // codes.
    private static final List<String> MALARIA_ICD_CODES = List.of("B50", "B51", "B54");

    private final MonthlyReportRepository monthlyReportRepository;
    private final MonthlyReportValueRepository monthlyReportValueRepository;
    private final ClinicRepository clinicRepository;
    private final EncounterRepository encounterRepository;
    private final ConditionRepository conditionRepository;
    private final ServiceRequestRepository serviceRequestRepository;
    private final AuditLogService auditLogService;

    public ReportGenerationService(MonthlyReportRepository monthlyReportRepository,
                                    MonthlyReportValueRepository monthlyReportValueRepository,
                                    ClinicRepository clinicRepository, EncounterRepository encounterRepository,
                                    ConditionRepository conditionRepository,
                                    ServiceRequestRepository serviceRequestRepository,
                                    AuditLogService auditLogService) {
        this.monthlyReportRepository = monthlyReportRepository;
        this.monthlyReportValueRepository = monthlyReportValueRepository;
        this.clinicRepository = clinicRepository;
        this.encounterRepository = encounterRepository;
        this.conditionRepository = conditionRepository;
        this.serviceRequestRepository = serviceRequestRepository;
        this.auditLogService = auditLogService;
    }

    // Needs an active transaction because deleteByReportId below is a
    // derived bulk delete query - those run directly against the database
    // and throw TransactionRequiredException without one, same reasoning
    // as MatchCandidateService.confirm's reassignPatient call.
    //
    // Safe to call again for the same clinic+period - regenerates the
    // numbers from scratch and resets status to DRAFT, so a report that
    // was already submitted needs a fresh POST .../submit afterward
    // rather than silently keeping a stale SUBMITTED status.
    @Transactional
    public MonthlyReportResponse generate(UUID clinicId, String period) {
        if (!clinicRepository.existsById(clinicId)) {
            throw new NotFoundException("clinic not found: " + clinicId);
        }

        YearMonth yearMonth = parsePeriod(period);
        Instant periodStart = yearMonth.atDay(1).atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant periodEnd = yearMonth.plusMonths(1).atDay(1).atStartOfDay(ZoneOffset.UTC).toInstant();

        MonthlyReport report = monthlyReportRepository.findByClinicIdAndPeriod(clinicId, period)
                .orElseGet(() -> new MonthlyReport(UUID.randomUUID(), clinicId, period, Instant.now()));

        if (report.getStatus() != ReportStatus.DRAFT) {
            report.setStatus(ReportStatus.DRAFT);
            report.setSubmittedAt(null);
            report.setSubmissionError(null);
        }
        report = monthlyReportRepository.save(report);
        monthlyReportValueRepository.deleteByReportId(report.getId());

        long outpatientAttendances = encounterRepository.countByClinicIdAndStartedAtBetween(clinicId, periodStart, periodEnd);
        long malariaCasesConfirmed = conditionRepository.countByClinicAndIcdCodesInPeriod(
                clinicId.toString(), MALARIA_ICD_CODES, periodStart, periodEnd);
        long labTestsCompleted = serviceRequestRepository.countCompletedByClinicInPeriod(
                clinicId.toString(), periodStart, periodEnd);

        List<MonthlyReportValue> values = List.of(
                new MonthlyReportValue(UUID.randomUUID(), report.getId(), ReportIndicator.OUTPATIENT_ATTENDANCES, outpatientAttendances),
                new MonthlyReportValue(UUID.randomUUID(), report.getId(), ReportIndicator.MALARIA_CASES_CONFIRMED, malariaCasesConfirmed),
                new MonthlyReportValue(UUID.randomUUID(), report.getId(), ReportIndicator.LAB_TESTS_COMPLETED, labTestsCompleted));
        monthlyReportValueRepository.saveAll(values);

        auditLogService.record("GENERATE_REPORT", null, "clinic " + clinicId + " period " + period);

        return MonthlyReportResponse.from(report, values);
    }

    public MonthlyReportResponse getByClinicAndPeriod(UUID clinicId, String period) {
        MonthlyReport report = monthlyReportRepository.findByClinicIdAndPeriod(clinicId, period)
                .orElseThrow(() -> new NotFoundException("no report generated for clinic " + clinicId + " period " + period));
        return MonthlyReportResponse.from(report, monthlyReportValueRepository.findByReportId(report.getId()));
    }

    public MonthlyReportResponse getById(UUID reportId) {
        MonthlyReport report = requireById(reportId);
        return MonthlyReportResponse.from(report, monthlyReportValueRepository.findByReportId(report.getId()));
    }

    MonthlyReport requireById(UUID reportId) {
        return monthlyReportRepository.findById(reportId)
                .orElseThrow(() -> new NotFoundException("report not found: " + reportId));
    }

    List<MonthlyReportValue> valuesFor(UUID reportId) {
        return monthlyReportValueRepository.findByReportId(reportId);
    }

    void save(MonthlyReport report) {
        monthlyReportRepository.save(report);
    }

    private YearMonth parsePeriod(String period) {
        try {
            return YearMonth.parse(period);
        } catch (java.time.format.DateTimeParseException e) {
            throw new IllegalArgumentException("period must be in yyyy-MM form, e.g. 2026-12: " + period);
        }
    }
}
