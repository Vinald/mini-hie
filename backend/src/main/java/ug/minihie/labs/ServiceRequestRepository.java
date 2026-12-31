package ug.minihie.labs;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface ServiceRequestRepository extends JpaRepository<ServiceRequest, UUID> {

    List<ServiceRequest> findByPatientIdOrderByOrderedAtAsc(UUID patientId);

    // Stage 5's "lab tests completed" indicator - counts by when the test
    // was ordered, not when the result landed, so a report only ever
    // needs one time field (orderedAt) rather than reconciling two. Same
    // native-query reasoning as ConditionRepository's indicator query.
    @Query(value = """
            select count(*) from service_request sr
            join encounter e on e.id = sr.encounter_id
            where e.clinic_id = :clinicId
            and sr.status = 'COMPLETED'
            and sr.ordered_at >= :periodStart
            and sr.ordered_at < :periodEnd
            """, nativeQuery = true)
    long countCompletedByClinicInPeriod(@Param("clinicId") String clinicId,
                                         @Param("periodStart") Instant periodStart, @Param("periodEnd") Instant periodEnd);
}
