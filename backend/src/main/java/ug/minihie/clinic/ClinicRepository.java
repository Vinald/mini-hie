package ug.minihie.clinic;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ClinicRepository extends JpaRepository<Clinic, UUID> {

    List<Clinic> findAllByOrderByNameAsc();
}
