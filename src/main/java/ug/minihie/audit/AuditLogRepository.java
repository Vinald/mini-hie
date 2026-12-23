package ug.minihie.audit;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface AuditLogRepository extends JpaRepository<AuditLog, UUID> {

    List<AuditLog> findAllByOrderByOccurredAtDesc();

    List<AuditLog> findByPatientIdOrderByOccurredAtDesc(UUID patientId);
}
