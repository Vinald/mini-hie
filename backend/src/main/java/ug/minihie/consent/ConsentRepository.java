package ug.minihie.consent;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ConsentRepository extends JpaRepository<Consent, UUID> {

    List<Consent> findByPatientIdOrderByGrantedAtAsc(UUID patientId);

    // The one check PatientAccessGuard actually cares about: is there a
    // currently-active (not revoked) consent letting this clinic see this
    // patient.
    boolean existsByPatientIdAndClinicIdAndRevokedAtIsNull(UUID patientId, UUID clinicId);
}
