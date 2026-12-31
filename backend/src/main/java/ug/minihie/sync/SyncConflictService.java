package ug.minihie.sync;

import org.springframework.stereotype.Service;
import ug.minihie.audit.AuditLogService;
import ug.minihie.common.NotFoundException;
import ug.minihie.patient.Patient;
import ug.minihie.patient.PatientRepository;
import ug.minihie.patient.PatientSummary;
import ug.minihie.security.AuthenticatedUser;
import ug.minihie.security.CurrentUserProvider;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class SyncConflictService {

    private final SyncConflictRepository conflictRepository;
    private final PatientRepository patientRepository;
    private final CurrentUserProvider currentUserProvider;
    private final AuditLogService auditLogService;

    public SyncConflictService(SyncConflictRepository conflictRepository, PatientRepository patientRepository,
                                CurrentUserProvider currentUserProvider, AuditLogService auditLogService) {
        this.conflictRepository = conflictRepository;
        this.patientRepository = patientRepository;
        this.currentUserProvider = currentUserProvider;
        this.auditLogService = auditLogService;
    }

    public List<SyncConflictResponse> listByStatus(SyncConflictStatus status) {
        List<SyncConflict> conflicts = conflictRepository.findByStatus(status);
        Map<UUID, PatientSummary> patients = patientRepository
                .findAllById(conflicts.stream().map(SyncConflict::getPatientId).distinct().toList())
                .stream()
                .collect(Collectors.toMap(Patient::getId, PatientSummary::from));
        return conflicts.stream().map(c -> SyncConflictResponse.from(c, patients.get(c.getPatientId()))).toList();
    }

    // Accepting applies the offline edit over whatever the patient's
    // current data is - a human has decided this is correct despite the
    // version mismatch, so it bypasses the optimistic-concurrency check
    // entirely rather than going back through
    // PatientService.updateContact's version comparison (which would just
    // reject it again for the same reason it conflicted in the first
    // place). Rejecting leaves the patient untouched.
    public SyncConflictResponse resolve(UUID conflictId, boolean acceptClient) {
        SyncConflict conflict = conflictRepository.findById(conflictId)
                .orElseThrow(() -> new NotFoundException("sync conflict not found: " + conflictId));

        if (conflict.getStatus() != SyncConflictStatus.PENDING) {
            throw new IllegalStateException("sync conflict already resolved: " + conflictId);
        }

        if (acceptClient) {
            Patient patient = patientRepository.findById(conflict.getPatientId())
                    .orElseThrow(() -> new NotFoundException("patient not found: " + conflict.getPatientId()));
            patient.updateContact(conflict.getRequestedPhone(), conflict.getRequestedNationalId());
            patientRepository.save(patient);
        }

        AuthenticatedUser user = currentUserProvider.current();
        conflict.setStatus(SyncConflictStatus.RESOLVED);
        conflict.setAccepted(acceptClient);
        conflict.setResolvedBy(user.username());
        conflict.setResolvedAt(Instant.now());
        conflictRepository.save(conflict);

        auditLogService.record("RESOLVE_SYNC_CONFLICT", conflict.getPatientId(),
                (acceptClient ? "accepted" : "rejected") + " by " + user.username());

        return SyncConflictResponse.from(conflict,
                patientRepository.findById(conflict.getPatientId()).map(PatientSummary::from).orElse(null));
    }
}
