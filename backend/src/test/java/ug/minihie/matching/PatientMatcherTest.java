package ug.minihie.matching;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ug.minihie.patient.Gender;
import ug.minihie.patient.Patient;
import ug.minihie.patient.PatientRegistrationRequest;
import ug.minihie.patient.PatientRepository;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

// PatientRepository is mocked rather than hitting a real database - this
// is testing PatientMatcher's decision logic (blocking + thresholds), not
// the repository or the schema, so a real PatientSimilarityScorer plus a
// mocked PatientRepository is the right boundary. See docs/DESIGN.md Stage 2.
@ExtendWith(MockitoExtension.class)
class PatientMatcherTest {

    @Mock
    private PatientRepository patientRepository;

    private PatientMatcher matcher;

    @BeforeEach
    void setUp() {
        matcher = new PatientMatcher(patientRepository, new PatientSimilarityScorer());
    }

    @Test
    void noBlockedCandidatesMeansNewPatient() {
        PatientRegistrationRequest request = request("Amina", "Okello", LocalDate.of(1990, 4, 12), null, null);

        when(patientRepository.findByBirthDate(request.birthDate())).thenReturn(List.of());
        when(patientRepository.findByFamilyNameIgnoreCaseStartingWith(anyString())).thenReturn(List.of());

        MatchOutcome outcome = matcher.evaluate(request);

        assertEquals(MatchOutcome.Type.NEW, outcome.type());
    }

    @Test
    void exactNationalIdMatchIsAutoMatchedWithoutScoring() {
        Patient existing = patient("Amina", "Okello", LocalDate.of(1990, 4, 12), "UG-NID-10021", null);
        // A deliberately dissimilar name on purpose - the national id
        // match should short-circuit before any name comparison happens.
        PatientRegistrationRequest request = request("Zulu", "Kamau", LocalDate.of(2000, 1, 1), "UG-NID-10021", null);

        when(patientRepository.findFirstByNationalId("UG-NID-10021")).thenReturn(Optional.of(existing));

        MatchOutcome outcome = matcher.evaluate(request);

        assertEquals(MatchOutcome.Type.AUTO_MATCH, outcome.type());
        assertEquals(existing.getId(), outcome.autoMatchedPatientId());
    }

    @Test
    void highSimilarityWithoutNationalIdIsAutoMatched() {
        Patient existing = patient("Amina", "Okello", LocalDate.of(1990, 4, 12), null, "+256700111222");
        PatientRegistrationRequest request = request("Amina", "Okello", LocalDate.of(1990, 4, 12), null, "+256700111222");

        when(patientRepository.findByBirthDate(request.birthDate())).thenReturn(List.of(existing));
        when(patientRepository.findByFamilyNameIgnoreCaseStartingWith(anyString())).thenReturn(List.of(existing));

        MatchOutcome outcome = matcher.evaluate(request);

        assertEquals(MatchOutcome.Type.AUTO_MATCH, outcome.type());
        assertEquals(existing.getId(), outcome.autoMatchedPatientId());
    }

    @Test
    void moderateSimilarityIsAPossibleMatchNotAutoMatched() {
        // Misspelled family name, same birth date, different phone - the
        // exact "noisy near-duplicate" scenario from docs/DESIGN.md Stage 2.
        Patient existing = patient("Amina", "Okello", LocalDate.of(1990, 4, 12), null, "+256700111222");
        PatientRegistrationRequest request = request("Amina", "Okelllo", LocalDate.of(1990, 4, 12), null, "+256799000000");

        when(patientRepository.findByBirthDate(request.birthDate())).thenReturn(List.of(existing));
        when(patientRepository.findByFamilyNameIgnoreCaseStartingWith(anyString())).thenReturn(List.of(existing));

        MatchOutcome outcome = matcher.evaluate(request);

        assertEquals(MatchOutcome.Type.POSSIBLE_MATCH, outcome.type());
        assertEquals(1, outcome.possibleMatches().size());
        assertEquals(existing.getId(), outcome.possibleMatches().get(0).patientId());
    }

    @Test
    void lowSimilarityBlockedCandidateIsTreatedAsNewPatient() {
        Patient existing = patient("Amina", "Okello", LocalDate.of(1990, 4, 12), null, "+256700111222");
        // Shares a birth date (so it gets blocked in) but nothing else -
        // should fall through to NEW once scored below the possible
        // threshold.
        PatientRegistrationRequest request = request("Zulu", "Kamau", LocalDate.of(1990, 4, 12), null, "+256799000000");

        when(patientRepository.findByBirthDate(request.birthDate())).thenReturn(List.of(existing));
        when(patientRepository.findByFamilyNameIgnoreCaseStartingWith(anyString())).thenReturn(List.of());

        MatchOutcome outcome = matcher.evaluate(request);

        assertEquals(MatchOutcome.Type.NEW, outcome.type());
    }

    private Patient patient(String givenName, String familyName, LocalDate birthDate, String nationalId, String phone) {
        return new Patient(UUID.randomUUID(), givenName, familyName, birthDate, Gender.FEMALE,
                nationalId, phone, UUID.randomUUID(), Instant.now());
    }

    private PatientRegistrationRequest request(String givenName, String familyName, LocalDate birthDate, String nationalId, String phone) {
        return new PatientRegistrationRequest(givenName, familyName, birthDate, Gender.FEMALE, nationalId, phone, UUID.randomUUID());
    }
}
