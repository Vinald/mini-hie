package ug.minihie.matching;

import org.apache.commons.text.similarity.JaroWinklerSimilarity;
import org.springframework.stereotype.Component;
import ug.minihie.patient.Gender;
import ug.minihie.patient.Patient;
import ug.minihie.patient.PatientRegistrationRequest;

import java.time.LocalDate;
import java.util.Locale;

// Scores how likely two patient records are to be the same real person.
// No single field is trusted alone - see docs/DESIGN.md Stage 2 for why
// national ID, phone, and exact-spelling name matches all fail in normal,
// expected ways. This is a weighted sum of per-field similarity, in the
// spirit of Fellegi-Sunter record linkage, without the full statistical
// machinery - hand-picked weights are enough for this project's purpose.
@Component
public class PatientSimilarityScorer {

    private static final JaroWinklerSimilarity JARO_WINKLER = new JaroWinklerSimilarity();

    // Weights sum to 1.0. familyName and birthDate carry the most weight
    // since they're the most discriminating fields that are actually
    // almost always present; phone is weighted low on its own because it's
    // commonly shared across a household (see docs/DESIGN.md).
    private static final double WEIGHT_FAMILY_NAME = 0.35;
    private static final double WEIGHT_GIVEN_NAME = 0.15;
    private static final double WEIGHT_BIRTH_DATE = 0.30;
    private static final double WEIGHT_GENDER = 0.05;
    private static final double WEIGHT_PHONE = 0.15;

    public ScoreResult score(PatientRegistrationRequest candidate, Patient existing) {
        double familyNameScore = nameSimilarity(candidate.familyName(), existing.getFamilyName());
        double givenNameScore = nameSimilarity(candidate.givenName(), existing.getGivenName());
        double birthDateScore = birthDateSimilarity(candidate.birthDate(), existing.getBirthDate());
        double genderScore = exactMatch(candidate.gender(), existing.getGender());
        double phoneScore = exactMatch(candidate.phone(), existing.getPhone());

        double total = familyNameScore * WEIGHT_FAMILY_NAME
                + givenNameScore * WEIGHT_GIVEN_NAME
                + birthDateScore * WEIGHT_BIRTH_DATE
                + genderScore * WEIGHT_GENDER
                + phoneScore * WEIGHT_PHONE;

        String breakdown = "familyName=%.2f,givenName=%.2f,birthDate=%.2f,gender=%.2f,phone=%.2f"
                .formatted(familyNameScore, givenNameScore, birthDateScore, genderScore, phoneScore);

        return new ScoreResult(total, breakdown);
    }

    private double nameSimilarity(String a, String b) {
        if (a == null || b == null) {
            return 0.0;
        }
        return JARO_WINKLER.apply(a.toLowerCase(Locale.ROOT), b.toLowerCase(Locale.ROOT));
    }

    // Exact match scores 1.0, same birth year but different month/day
    // scores partial credit (a common case when only a birth year was
    // ever recorded), anything else scores 0.
    private double birthDateSimilarity(LocalDate a, LocalDate b) {
        if (a == null || b == null) {
            return 0.0;
        }
        if (a.equals(b)) {
            return 1.0;
        }
        if (a.getYear() == b.getYear()) {
            return 0.5;
        }
        return 0.0;
    }

    private double exactMatch(Gender a, Gender b) {
        return (a != null && a == b) ? 1.0 : 0.0;
    }

    private double exactMatch(String a, String b) {
        return (a != null && a.equals(b)) ? 1.0 : 0.0;
    }

    public record ScoreResult(double total, String breakdown) {
    }
}
