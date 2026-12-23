package ug.minihie.condition;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ConditionRepository extends JpaRepository<Condition, UUID> {

    List<Condition> findByPatientIdOrderByRecordedAtAsc(UUID patientId);
}
