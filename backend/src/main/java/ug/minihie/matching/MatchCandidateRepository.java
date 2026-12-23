package ug.minihie.matching;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface MatchCandidateRepository extends JpaRepository<MatchCandidate, UUID> {

    List<MatchCandidate> findByStatus(MatchCandidateStatus status);
}
