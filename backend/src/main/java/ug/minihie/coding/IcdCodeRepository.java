package ug.minihie.coding;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface IcdCodeRepository extends JpaRepository<IcdCode, String> {

    // Backs GET /codes/icd?q= - a simple substring search over both the
    // code and its display text, since a clinician searching rarely knows
    // the exact code (that's the whole point of a search endpoint instead
    // of expecting codes to be memorized - see docs/DESIGN.md Stage 3).
    List<IcdCode> findByDisplayContainingIgnoreCaseOrCodeContainingIgnoreCase(String displayQuery, String codeQuery);
}
