package ug.minihie.patient;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PatientRepository extends JpaRepository<Patient, UUID> {

    List<Patient> findByClinicId(UUID clinicId);

    // Stage 2 "blocking" - cheap pre-filters run before expensive
    // similarity scoring, so the matcher never compares a new patient
    // against every row in the table. See ug.minihie.matching.PatientMatcher.
    List<Patient> findByBirthDate(LocalDate birthDate);

    List<Patient> findByFamilyNameIgnoreCaseStartingWith(String familyNamePrefix);

    // Stage 2's deterministic fast path - backed by idx_patient_national_id
    // (V21) so it's an index lookup, not a scan of every patient.
    Optional<Patient> findFirstByNationalId(String nationalId);
}
