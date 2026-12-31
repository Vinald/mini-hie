package ug.minihie.consent;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import ug.minihie.audit.AuditLogService;
import ug.minihie.clinic.ClinicRepository;
import ug.minihie.common.NotFoundException;
import ug.minihie.patient.Patient;
import ug.minihie.patient.PatientRepository;
import ug.minihie.security.AuthenticatedUser;
import ug.minihie.security.CurrentUserProvider;
import ug.minihie.security.PatientAccessGuard;
import ug.minihie.security.Role;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class ConsentService {

    private final ConsentRepository consentRepository;
    private final PatientRepository patientRepository;
    private final ClinicRepository clinicRepository;
    private final CurrentUserProvider currentUserProvider;
    private final AuditLogService auditLogService;
    private final PatientAccessGuard patientAccessGuard;

    public ConsentService(ConsentRepository consentRepository, PatientRepository patientRepository,
                           ClinicRepository clinicRepository, CurrentUserProvider currentUserProvider,
                           AuditLogService auditLogService, PatientAccessGuard patientAccessGuard) {
        this.consentRepository = consentRepository;
        this.patientRepository = patientRepository;
        this.clinicRepository = clinicRepository;
        this.currentUserProvider = currentUserProvider;
        this.auditLogService = auditLogService;
        this.patientAccessGuard = patientAccessGuard;
    }

    // Only the patient's own registering clinic can grant consent to
    // share that patient's records elsewhere - a clinician at an
    // unrelated clinic has no standing to consent on a patient's behalf.
    // RECORDS_OFFICER bypasses this (same oversight reasoning as
    // PatientAccessGuard).
    public ConsentResponse grant(UUID patientId, ConsentRequest request) {
        Patient patient = patientRepository.findById(patientId)
                .orElseThrow(() -> new NotFoundException("patient not found: " + patientId));

        AuthenticatedUser user = currentUserProvider.current();
        if (user.role() == Role.CLINICIAN && !patient.getClinicId().equals(user.clinicId())) {
            throw new AccessDeniedException("only the patient's own clinic may grant consent");
        }

        if (!clinicRepository.existsById(request.clinicId())) {
            throw new NotFoundException("clinic not found: " + request.clinicId());
        }

        Consent consent = new Consent(UUID.randomUUID(), patientId, request.clinicId(), user.username(), Instant.now());
        consent = consentRepository.save(consent);

        auditLogService.record("GRANT_CONSENT", patientId, "clinic " + request.clinicId() + " granted by " + user.username());

        return ConsentResponse.from(consent);
    }

    public ConsentResponse revoke(UUID consentId) {
        Consent consent = consentRepository.findById(consentId)
                .orElseThrow(() -> new NotFoundException("consent not found: " + consentId));

        if (consent.getRevokedAt() != null) {
            throw new IllegalStateException("consent already revoked: " + consentId);
        }

        AuthenticatedUser user = currentUserProvider.current();
        if (user.role() == Role.CLINICIAN) {
            Patient patient = patientRepository.findById(consent.getPatientId())
                    .orElseThrow(() -> new NotFoundException("patient not found: " + consent.getPatientId()));
            if (!patient.getClinicId().equals(user.clinicId())) {
                throw new AccessDeniedException("only the patient's own clinic may revoke consent");
            }
        }

        consent.setRevokedAt(Instant.now());
        consentRepository.save(consent);

        auditLogService.record("REVOKE_CONSENT", consent.getPatientId(), "revoked by " + user.username());

        return ConsentResponse.from(consent);
    }

    public List<ConsentResponse> listByPatient(UUID patientId) {
        Patient patient = patientRepository.findById(patientId)
                .orElseThrow(() -> new NotFoundException("patient not found: " + patientId));
        patientAccessGuard.assertCanView(patientId, patient.getClinicId(), "VIEW_CONSENTS");

        return consentRepository.findByPatientIdOrderByGrantedAtAsc(patientId).stream()
                .map(ConsentResponse::from)
                .toList();
    }
}
