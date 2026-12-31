package ug.minihie.reporting;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ug.minihie.audit.AuditLogService;
import ug.minihie.clinic.ClinicRepository;
import ug.minihie.common.NotFoundException;
import ug.minihie.condition.ConditionRepository;
import ug.minihie.encounter.EncounterRepository;
import ug.minihie.labs.ServiceRequestRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

// All repositories mocked - this tests ReportGenerationService's own
// logic (period parsing, draft-reset behavior, assembling the three
// indicator values), not the database. See docs/DESIGN.md Stage 5.
@ExtendWith(MockitoExtension.class)
class ReportGenerationServiceTest {

    @Mock
    private MonthlyReportRepository monthlyReportRepository;
    @Mock
    private MonthlyReportValueRepository monthlyReportValueRepository;
    @Mock
    private ClinicRepository clinicRepository;
    @Mock
    private EncounterRepository encounterRepository;
    @Mock
    private ConditionRepository conditionRepository;
    @Mock
    private ServiceRequestRepository serviceRequestRepository;
    @Mock
    private AuditLogService auditLogService;

    private ReportGenerationService service;
    private final UUID clinicId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        service = new ReportGenerationService(monthlyReportRepository, monthlyReportValueRepository, clinicRepository,
                encounterRepository, conditionRepository, serviceRequestRepository, auditLogService);
    }

    @Test
    void generateComputesAllThreeIndicatorsForTheRequestedMonth() {
        when(clinicRepository.existsById(clinicId)).thenReturn(true);
        when(monthlyReportRepository.findByClinicIdAndPeriod(clinicId, "2026-11")).thenReturn(Optional.empty());
        when(monthlyReportRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(encounterRepository.countByClinicIdAndStartedAtBetween(any(), any(), any())).thenReturn(42L);
        when(conditionRepository.countByClinicAndIcdCodesInPeriod(anyString(), any(), any(), any())).thenReturn(7L);
        when(serviceRequestRepository.countCompletedByClinicInPeriod(anyString(), any(), any())).thenReturn(13L);

        MonthlyReportResponse response = service.generate(clinicId, "2026-11");

        assertEquals(ReportStatus.DRAFT, response.status());
        assertEquals(42L, response.values().get(ReportIndicator.OUTPATIENT_ATTENDANCES));
        assertEquals(7L, response.values().get(ReportIndicator.MALARIA_CASES_CONFIRMED));
        assertEquals(13L, response.values().get(ReportIndicator.LAB_TESTS_COMPLETED));
    }

    @Test
    void regeneratingAnAlreadySubmittedReportResetsItToDraft() {
        MonthlyReport submitted = new MonthlyReport(UUID.randomUUID(), clinicId, "2026-11", Instant.now());
        submitted.setStatus(ReportStatus.SUBMITTED);
        submitted.setSubmittedAt(Instant.now());

        when(clinicRepository.existsById(clinicId)).thenReturn(true);
        when(monthlyReportRepository.findByClinicIdAndPeriod(clinicId, "2026-11")).thenReturn(Optional.of(submitted));
        when(monthlyReportRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(encounterRepository.countByClinicIdAndStartedAtBetween(any(), any(), any())).thenReturn(0L);
        when(conditionRepository.countByClinicAndIcdCodesInPeriod(anyString(), any(), any(), any())).thenReturn(0L);
        when(serviceRequestRepository.countCompletedByClinicInPeriod(anyString(), any(), any())).thenReturn(0L);

        MonthlyReportResponse response = service.generate(clinicId, "2026-11");

        assertEquals(ReportStatus.DRAFT, response.status());
        assertNull(response.submittedAt());
    }

    @Test
    void generatingForAnUnknownClinicThrowsNotFound() {
        when(clinicRepository.existsById(clinicId)).thenReturn(false);

        assertThrows(NotFoundException.class, () -> service.generate(clinicId, "2026-11"));
    }

    @Test
    void aMalformedPeriodThrowsIllegalArgument() {
        when(clinicRepository.existsById(clinicId)).thenReturn(true);

        assertThrows(IllegalArgumentException.class, () -> service.generate(clinicId, "not-a-period"));
    }
}
