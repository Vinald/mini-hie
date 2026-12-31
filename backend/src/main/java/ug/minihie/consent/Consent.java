package ug.minihie.consent;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

// Patient-level, not encounter-level: once a patient consents to let a
// clinic see their shared history, that clinic can see all of it, not
// just specific visits - see docs/DESIGN.md Stage 4 and
// PatientAccessGuard, which is what actually enforces this.
@Entity
@Table(name = "consent")
public class Consent {

    @Id
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID id;

    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID patientId;

    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID clinicId;

    private String grantedBy;
    private Instant grantedAt;
    private Instant revokedAt;

    protected Consent() {
        // required by JPA
    }

    public Consent(UUID id, UUID patientId, UUID clinicId, String grantedBy, Instant grantedAt) {
        this.id = id;
        this.patientId = patientId;
        this.clinicId = clinicId;
        this.grantedBy = grantedBy;
        this.grantedAt = grantedAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getPatientId() {
        return patientId;
    }

    public UUID getClinicId() {
        return clinicId;
    }

    public String getGrantedBy() {
        return grantedBy;
    }

    public Instant getGrantedAt() {
        return grantedAt;
    }

    public Instant getRevokedAt() {
        return revokedAt;
    }

    public void setRevokedAt(Instant revokedAt) {
        this.revokedAt = revokedAt;
    }
}
