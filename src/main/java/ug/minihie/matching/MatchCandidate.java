package ug.minihie.matching;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

// A scored comparison between two patients that PatientMatcher wasn't
// confident enough to either auto-merge or dismiss outright - the "I'm not
// sure" middle outcome described in docs/PLAN.md Stage 2. Sits in a human
// review queue until confirmed or rejected.
@Entity
@Table(name = "match_candidate")
public class MatchCandidate {

    @Id
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID id;

    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID patientAId;

    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID patientBId;

    private double score;

    // Per-field similarity scores, kept as display text for debugging and
    // for tuning thresholds later - never parsed back by the app itself.
    private String scoreBreakdown;

    @Enumerated(EnumType.STRING)
    private MatchCandidateStatus status;

    private String reviewedBy;
    private Instant reviewedAt;
    private Instant createdAt;

    protected MatchCandidate() {
        // required by JPA
    }

    public MatchCandidate(UUID id, UUID patientAId, UUID patientBId, double score,
                           String scoreBreakdown, Instant createdAt) {
        this.id = id;
        this.patientAId = patientAId;
        this.patientBId = patientBId;
        this.score = score;
        this.scoreBreakdown = scoreBreakdown;
        this.status = MatchCandidateStatus.PENDING;
        this.createdAt = createdAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getPatientAId() {
        return patientAId;
    }

    public UUID getPatientBId() {
        return patientBId;
    }

    public double getScore() {
        return score;
    }

    public String getScoreBreakdown() {
        return scoreBreakdown;
    }

    public MatchCandidateStatus getStatus() {
        return status;
    }

    public void setStatus(MatchCandidateStatus status) {
        this.status = status;
    }

    public String getReviewedBy() {
        return reviewedBy;
    }

    public void setReviewedBy(String reviewedBy) {
        this.reviewedBy = reviewedBy;
    }

    public Instant getReviewedAt() {
        return reviewedAt;
    }

    public void setReviewedAt(Instant reviewedAt) {
        this.reviewedAt = reviewedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
