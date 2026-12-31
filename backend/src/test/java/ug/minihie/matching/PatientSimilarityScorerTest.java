package ug.minihie.matching;

import org.junit.jupiter.api.Test;
import ug.minihie.patient.Gender;
import ug.minihie.patient.Patient;
import ug.minihie.patient.PatientRegistrationRequest;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Unit tests for the weighted scoring at the heart of Stage 2 - see
// docs/DESIGN.md. No Spring context, no database: PatientSimilarityScorer
// has no dependencies of its own, so this is pure logic testing.
class PatientSimilarityScorerTest {

    private final PatientSimilarityScorer scorer = new PatientSimilarityScorer();

    @Test
    void identicalRecordsScoreNearOne() {
        Patient existing = patient("Amina", "Okello", LocalDate.of(1990, 4, 12), Gender.FEMALE, "+256700111222");
        PatientRegistrationRequest candidate = request("Amina", "Okello", LocalDate.of(1990, 4, 12), Gender.FEMALE, "+256700111222");

        PatientSimilarityScorer.ScoreResult result = scorer.score(candidate, existing);

        assertEquals(1.0, result.total(), 0.001);
    }

    @Test
    void completelyDifferentRecordsStayBelowPossibleMatchThreshold() {
        // Jaro-Winkler gives arbitrary short strings a nonzero baseline
        // similarity just from incidental shared letters/positions, so the
        // real invariant isn't "near zero" - it's "stays below the
        // threshold PatientMatcher uses to even consider a match" (0.55).
        Patient existing = patient("Amina", "Okello", LocalDate.of(1990, 4, 12), Gender.FEMALE, "+256700111222");
        PatientRegistrationRequest candidate = request("Peter", "Ssali", LocalDate.of(1978, 1, 1), Gender.MALE, "+256799999999");

        PatientSimilarityScorer.ScoreResult result = scorer.score(candidate, existing);

        assertTrue(result.total() < 0.55, "expected a score below the possible-match threshold but got " + result.total());
    }

    @Test
    void misspelledFamilyNameStillScoresHigh() {
        // The exact scenario Stage 2 exists for - see docs/DESIGN.md on why
        // spelling variation shouldn't be treated as "not a match".
        Patient existing = patient("Amina", "Okello", LocalDate.of(1990, 4, 12), Gender.FEMALE, "+256700111222");
        PatientRegistrationRequest candidate = request("Amina", "Okelo", LocalDate.of(1990, 4, 12), Gender.FEMALE, "+256700111222");

        PatientSimilarityScorer.ScoreResult result = scorer.score(candidate, existing);

        assertTrue(result.total() > 0.85, "expected a high score but got " + result.total());
    }

    @Test
    void sharedPhoneAloneIsNotEnoughToMatch() {
        // See docs/DESIGN.md Stage 2: a phone is often shared across a
        // household, so it must never be decisive on its own.
        Patient existing = patient("Amina", "Okello", LocalDate.of(1990, 4, 12), Gender.FEMALE, "+256700111222");
        PatientRegistrationRequest candidate = request("Peter", "Ssali", LocalDate.of(1978, 1, 1), Gender.MALE, "+256700111222");

        PatientSimilarityScorer.ScoreResult result = scorer.score(candidate, existing);

        assertTrue(result.total() < 0.55, "a shared phone alone should not reach the possible-match threshold, got " + result.total());
    }

    @Test
    void sameBirthYearDifferentDayGetsPartialCredit() {
        Patient existing = patient("Amina", "Okello", LocalDate.of(1990, 4, 12), Gender.FEMALE, null);
        PatientRegistrationRequest candidate = request("Amina", "Okello", LocalDate.of(1990, 9, 30), Gender.FEMALE, null);

        PatientSimilarityScorer.ScoreResult result = scorer.score(candidate, existing);

        // familyName=1*0.35 + givenName=1*0.15 + birthDate=0.5*0.30 + gender=1*0.05 + phone=0*0.15 = 0.70
        assertEquals(0.70, result.total(), 0.01);
    }

    @Test
    void missingPhoneOnBothSidesDoesNotThrowAndIsNeverCountedAsEvidence() {
        // By design, an absent field on both sides scores 0, not 1 - the
        // absence of data is never itself evidence of a match (see
        // exactMatch()'s null handling). Two people who both happen to
        // have no phone on file shouldn't score higher because of it.
        Patient existing = patient("Amina", "Okello", LocalDate.of(1990, 4, 12), Gender.FEMALE, null);
        PatientRegistrationRequest candidate = request("Amina", "Okello", LocalDate.of(1990, 4, 12), Gender.FEMALE, null);

        double total = scorer.score(candidate, existing).total();

        // familyName=1*0.35 + givenName=1*0.15 + birthDate=1*0.30 + gender=1*0.05 + phone=0*0.15 = 0.85
        assertEquals(0.85, total, 0.001);
    }

    private Patient patient(String givenName, String familyName, LocalDate birthDate, Gender gender, String phone) {
        return new Patient(UUID.randomUUID(), givenName, familyName, birthDate, gender,
                null, phone, UUID.randomUUID(), Instant.now());
    }

    private PatientRegistrationRequest request(String givenName, String familyName, LocalDate birthDate, Gender gender, String phone) {
        return new PatientRegistrationRequest(givenName, familyName, birthDate, gender, null, phone, UUID.randomUUID());
    }
}
