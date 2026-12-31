package ug.minihie.security;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;
import ug.minihie.audit.AuditLogService;
import ug.minihie.consent.ConsentRepository;

import java.util.UUID;

// The one place Stage 4's "fully enforced" consent rule actually lives -
// see docs/DESIGN.md Stage 4. Used by every read path that can expose a
// patient's cross-clinic history (PatientService.getById,
// ConditionService.listByPatient): a clinician can always see a patient
// registered at their own clinic, and can see any patient at all once
// that patient has an active (not revoked) consent record for the
// clinician's clinic. RECORDS_OFFICER/ADMIN bypass this entirely - their
// oversight role (reviewing Stage 2 match candidates, managing consent)
// requires seeing across clinics regardless of consent.
@Component
public class PatientAccessGuard {

    private final CurrentUserProvider currentUserProvider;
    private final ConsentRepository consentRepository;
    private final AuditLogService auditLogService;

    public PatientAccessGuard(CurrentUserProvider currentUserProvider, ConsentRepository consentRepository,
                               AuditLogService auditLogService) {
        this.currentUserProvider = currentUserProvider;
        this.consentRepository = consentRepository;
        this.auditLogService = auditLogService;
    }

    public void assertCanView(UUID patientId, UUID patientOwnerClinicId, String viewAction) {
        AuthenticatedUser user = currentUserProvider.current();

        boolean allowed = user.role() != Role.CLINICIAN
                || patientOwnerClinicId.equals(user.clinicId())
                || consentRepository.existsByPatientIdAndClinicIdAndRevokedAtIsNull(patientId, user.clinicId());

        if (!allowed) {
            auditLogService.record("ACCESS_DENIED", patientId, "blocked view by " + user.username());
            throw new AccessDeniedException("no consent on file for this clinic to view this patient");
        }

        auditLogService.record(viewAction, patientId, "viewed by " + user.username());
    }
}
