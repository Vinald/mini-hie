package ug.minihie.reporting;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface MonthlyReportRepository extends JpaRepository<MonthlyReport, UUID> {

    Optional<MonthlyReport> findByClinicIdAndPeriod(UUID clinicId, String period);
}
