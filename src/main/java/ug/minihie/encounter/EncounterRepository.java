package ug.minihie.encounter;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface EncounterRepository extends JpaRepository<Encounter, UUID> {

    // Backs "fetch patient with visit history" - ordered oldest-first so
    // history reads top-to-bottom like a timeline.
    List<Encounter> findByPatientIdOrderByStartedAtAsc(UUID patientId);
}
