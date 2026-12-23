package ug.minihie.reporting;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface MonthlyReportValueRepository extends JpaRepository<MonthlyReportValue, UUID> {

    List<MonthlyReportValue> findByReportId(UUID reportId);

    void deleteByReportId(UUID reportId);
}
