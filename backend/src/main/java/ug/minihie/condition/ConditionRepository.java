package ug.minihie.condition;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface ConditionRepository extends JpaRepository<Condition, UUID> {

    List<Condition> findByPatientIdOrderByRecordedAtAsc(UUID patientId);

    // Stage 5's "malaria cases confirmed" indicator - a native query
    // because Condition only stores encounterId (a raw foreign key, not a
    // JPA association - see docs/DESIGN.md's architecture notes), so getting
    // from a condition to "which clinic" needs an explicit join to
    // encounter that plain derived-query methods can't express.
    @Query(value = """
            select count(*) from condition_record c
            join encounter e on e.id = c.encounter_id
            where e.clinic_id = :clinicId
            and c.icd_code in (:icdCodes)
            and c.recorded_at >= :periodStart
            and c.recorded_at < :periodEnd
            """, nativeQuery = true)
    long countByClinicAndIcdCodesInPeriod(@Param("clinicId") String clinicId, @Param("icdCodes") List<String> icdCodes,
                                          @Param("periodStart") Instant periodStart, @Param("periodEnd") Instant periodEnd);
}
