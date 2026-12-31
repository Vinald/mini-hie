package ug.minihie.labs;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface ObservationRepository extends JpaRepository<Observation, UUID> {

    // One query for every result across a patient's orders, rather than
    // one query per order - see ServiceRequestService.listByPatient.
    List<Observation> findByServiceRequestIdInOrderByResultedAtAsc(Collection<UUID> serviceRequestIds);
}
