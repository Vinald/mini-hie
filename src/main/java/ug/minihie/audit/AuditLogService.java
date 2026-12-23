package ug.minihie.audit;

import org.springframework.stereotype.Service;
import ug.minihie.security.AuthenticatedUser;
import ug.minihie.security.CurrentUserProvider;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;
    private final CurrentUserProvider currentUserProvider;

    public AuditLogService(AuditLogRepository auditLogRepository, CurrentUserProvider currentUserProvider) {
        this.auditLogRepository = auditLogRepository;
        this.currentUserProvider = currentUserProvider;
    }

    // Reads the caller off the current security context itself, rather
    // than taking username/role as parameters - every call site already
    // has an authenticated request in flight (this is only ever called
    // from inside an authenticated controller method), so there's nothing
    // for a caller to get wrong by passing the wrong user.
    public void record(String action, UUID patientId, String details) {
        AuthenticatedUser user = currentUserProvider.current();
        AuditLog entry = new AuditLog(UUID.randomUUID(), Instant.now(), user.username(),
                user.role().name(), action, patientId, details);
        auditLogRepository.save(entry);
    }

    public List<AuditLogResponse> listAll() {
        return auditLogRepository.findAllByOrderByOccurredAtDesc().stream().map(AuditLogResponse::from).toList();
    }

    public List<AuditLogResponse> listByPatient(UUID patientId) {
        return auditLogRepository.findByPatientIdOrderByOccurredAtDesc(patientId).stream().map(AuditLogResponse::from).toList();
    }
}
