package ug.minihie.matching;

import org.springframework.stereotype.Component;
import ug.minihie.patient.Patient;
import ug.minihie.patient.PatientRegistrationRequest;
import ug.minihie.patient.PatientRepository;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

// Decides whether a new patient registration is likely a duplicate of an
// existing patient, possibly from a different clinic - see docs/PLAN.md
// Stage 2, "the idea" the whole project is built around. Runs before the
// new patient row is saved.
@Component
public class PatientMatcher {

    // Chosen as reasonable starting points, not tuned against real data -
    // see docs/PLAN.md: thresholds should be tuned against a table of
    // realistic noisy-pair test cases, which this project doesn't have yet.
    private static final double AUTO_MATCH_THRESHOLD = 0.85;
    private static final double POSSIBLE_MATCH_THRESHOLD = 0.55;

    // How many leading characters of the family name are used for the
    // name-prefix block - short enough to tolerate a misspelled ending,
    // long enough to keep the candidate set small.
    private static final int FAMILY_NAME_BLOCK_PREFIX_LENGTH = 3;

    private final PatientRepository patientRepository;
    private final PatientSimilarityScorer scorer;

    public PatientMatcher(PatientRepository patientRepository, PatientSimilarityScorer scorer) {
        this.patientRepository = patientRepository;
        this.scorer = scorer;
    }

    public MatchOutcome evaluate(PatientRegistrationRequest candidate) {
        // Deterministic fast path: a shared, present national ID is
        // near-certain evidence, so it skips scoring entirely.
        if (candidate.nationalId() != null) {
            for (Patient existing : patientRepository.findAll()) {
                if (candidate.nationalId().equals(existing.getNationalId())) {
                    return new MatchOutcome(MatchOutcome.Type.AUTO_MATCH, existing.getId(), List.of());
                }
            }
        }

        List<Patient> blocked = blockCandidates(candidate);
        if (blocked.isEmpty()) {
            return new MatchOutcome(MatchOutcome.Type.NEW, null, List.of());
        }

        List<MatchOutcome.Candidate> scored = new ArrayList<>();
        for (Patient existing : blocked) {
            PatientSimilarityScorer.ScoreResult result = scorer.score(candidate, existing);
            scored.add(new MatchOutcome.Candidate(existing.getId(), result.total(), result.breakdown()));
        }

        MatchOutcome.Candidate best = scored.stream()
                .max(Comparator.comparingDouble(MatchOutcome.Candidate::score))
                .orElseThrow();

        if (best.score() >= AUTO_MATCH_THRESHOLD) {
            return new MatchOutcome(MatchOutcome.Type.AUTO_MATCH, best.patientId(), List.of());
        }

        List<MatchOutcome.Candidate> possibleMatches = scored.stream()
                .filter(c -> c.score() >= POSSIBLE_MATCH_THRESHOLD)
                .toList();

        if (!possibleMatches.isEmpty()) {
            return new MatchOutcome(MatchOutcome.Type.POSSIBLE_MATCH, null, possibleMatches);
        }

        return new MatchOutcome(MatchOutcome.Type.NEW, null, List.of());
    }

    // Blocking: narrows the comparison set with cheap indexed lookups
    // before running similarity scoring on each candidate, so matching
    // doesn't become an O(n) scan - let alone O(n^2) - over every patient
    // in the system. See docs/PLAN.md Stage 2.
    private List<Patient> blockCandidates(PatientRegistrationRequest candidate) {
        Map<UUID, Patient> candidates = new LinkedHashMap<>();

        if (candidate.birthDate() != null) {
            for (Patient p : patientRepository.findByBirthDate(candidate.birthDate())) {
                candidates.put(p.getId(), p);
            }
        }

        if (candidate.familyName() != null && candidate.familyName().length() >= FAMILY_NAME_BLOCK_PREFIX_LENGTH) {
            String prefix = candidate.familyName().substring(0, FAMILY_NAME_BLOCK_PREFIX_LENGTH);
            for (Patient p : patientRepository.findByFamilyNameIgnoreCaseStartingWith(prefix)) {
                candidates.put(p.getId(), p);
            }
        }

        return new ArrayList<>(candidates.values());
    }
}
