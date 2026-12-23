package ug.minihie.coding;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LoincCodeRepository extends JpaRepository<LoincCode, String> {

    List<LoincCode> findByDisplayContainingIgnoreCaseOrCodeContainingIgnoreCase(String displayQuery, String codeQuery);
}
