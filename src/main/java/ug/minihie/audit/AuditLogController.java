package ug.minihie.audit;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
public class AuditLogController {

    private final AuditLogService auditLogService;

    public AuditLogController(AuditLogService auditLogService) {
        this.auditLogService = auditLogService;
    }

    // Records office oversight only - a clinician doesn't get to see who
    // looked at what across the whole system, only their own clinic's
    // data (enforced separately by PatientAccessGuard).
    @PreAuthorize("hasAnyRole('RECORDS_OFFICER', 'ADMIN')")
    @GetMapping("/audit-logs")
    public List<AuditLogResponse> list(@RequestParam(required = false) UUID patientId) {
        return patientId != null ? auditLogService.listByPatient(patientId) : auditLogService.listAll();
    }
}
