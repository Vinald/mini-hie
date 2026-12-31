package ug.minihie.matching;

import ug.minihie.patient.PatientSummary;

import java.time.Instant;
import java.util.UUID;

public record MatchCandidateResponse(
        UUID id,
        UUID patientAId,
        UUID patientBId,
        PatientSummary patientA,
        PatientSummary patientB,
        double score,
        String scoreBreakdown,
        MatchCandidateStatus status,
        String reviewedBy,
        Instant reviewedAt,
        Instant createdAt
) {
    public static MatchCandidateResponse from(MatchCandidate candidate, PatientSummary patientA, PatientSummary patientB) {
        return new MatchCandidateResponse(
                candidate.getId(),
                candidate.getPatientAId(),
                candidate.getPatientBId(),
                patientA,
                patientB,
                candidate.getScore(),
                candidate.getScoreBreakdown(),
                candidate.getStatus(),
                candidate.getReviewedBy(),
                candidate.getReviewedAt(),
                candidate.getCreatedAt());
    }
}
