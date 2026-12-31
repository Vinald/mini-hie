package ug.minihie.matching;

import java.util.List;
import java.util.UUID;

// The three-way result of running PatientMatcher against a new patient
// registration - deliberately not a boolean. See docs/DESIGN.md Stage 2 for
// why collapsing this to "match or no match" would make the system falsely
// confident. AUTO_MATCH means "treat as the existing patient, don't create
// a new row"; POSSIBLE_MATCH means "create the new row, but also queue it
// for human review against these candidates"; NEW means no reason to
// suspect a duplicate.
public record MatchOutcome(
        Type type,
        UUID autoMatchedPatientId,
        List<Candidate> possibleMatches
) {
    public enum Type {
        AUTO_MATCH,
        POSSIBLE_MATCH,
        NEW
    }

    public record Candidate(UUID patientId, double score, String breakdown) {
    }
}
