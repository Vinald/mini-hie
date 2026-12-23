package ug.minihie.encounter;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface EncounterRepository extends JpaRepository<Encounter, UUID> {

    // Backs "fetch patient with visit history" - ordered oldest-first so
    // history reads top-to-bottom like a timeline.
    List<Encounter> findByPatientIdOrderByStartedAtAsc(UUID patientId);

    // Stage 5's "outpatient attendances" indicator - see
    // ug.minihie.reporting.ReportGenerationService.
    long countByClinicIdAndStartedAtBetween(UUID clinicId, Instant periodStart, Instant periodEnd);

    // Used by a confirmed Stage 2 match merge: moves every encounter from
    // the losing patient record onto the surviving one, so the merged
    // patient's history is complete instead of split across two rows.
    @Modifying
    @Query("update Encounter e set e.patientId = :survivorId where e.patientId = :loserId")
    void reassignPatient(@Param("loserId") UUID loserId, @Param("survivorId") UUID survivorId);
}
