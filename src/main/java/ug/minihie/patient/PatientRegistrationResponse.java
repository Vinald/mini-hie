package ug.minihie.patient;

import java.util.List;
import java.util.UUID;

// Response for POST /patients. matchStatus tells the caller what
// PatientMatcher decided - see ug.minihie.matching.MatchOutcome:
// "CREATED" (no suspected duplicate), "AUTO_MATCHED" (treated as an
// existing patient, no new row made), or "POSSIBLE_MATCH" (a new row was
// made, but it's sitting in the review queue against the listed candidates).
public record PatientRegistrationResponse(
        PatientResponse patient,
        String matchStatus,
        List<PossibleMatch> possibleMatches
) {
    public record PossibleMatch(UUID patientId, double score) {
    }
}
