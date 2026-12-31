package ug.minihie.sync;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

// A queued UPSERT_PATIENT_CONTACT operation that couldn't be applied
// because the patient had already moved past the version the offline
// device last saw - see V20__create_sync_conflict_table.sql and
// docs/DESIGN.md Stage 6. Sits here until a records officer accepts or
// rejects it.
@Entity
@Table(name = "sync_conflict")
public class SyncConflict {

    @Id
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID id;

    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID patientId;

    private String idempotencyKey;

    private long expectedVersion;
    private long serverCurrentVersion;

    private String requestedPhone;
    private String requestedNationalId;
    private Instant clientRecordedAt;

    @Enumerated(EnumType.STRING)
    private SyncConflictStatus status;

    private String resolvedBy;
    private Instant resolvedAt;
    private Boolean accepted;
    private Instant createdAt;

    protected SyncConflict() {
        // required by JPA
    }

    public SyncConflict(UUID id, UUID patientId, String idempotencyKey, long expectedVersion, long serverCurrentVersion,
                         String requestedPhone, String requestedNationalId, Instant clientRecordedAt, Instant createdAt) {
        this.id = id;
        this.patientId = patientId;
        this.idempotencyKey = idempotencyKey;
        this.expectedVersion = expectedVersion;
        this.serverCurrentVersion = serverCurrentVersion;
        this.requestedPhone = requestedPhone;
        this.requestedNationalId = requestedNationalId;
        this.clientRecordedAt = clientRecordedAt;
        this.status = SyncConflictStatus.PENDING;
        this.createdAt = createdAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getPatientId() {
        return patientId;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public long getExpectedVersion() {
        return expectedVersion;
    }

    public long getServerCurrentVersion() {
        return serverCurrentVersion;
    }

    public String getRequestedPhone() {
        return requestedPhone;
    }

    public String getRequestedNationalId() {
        return requestedNationalId;
    }

    public Instant getClientRecordedAt() {
        return clientRecordedAt;
    }

    public SyncConflictStatus getStatus() {
        return status;
    }

    public void setStatus(SyncConflictStatus status) {
        this.status = status;
    }

    public String getResolvedBy() {
        return resolvedBy;
    }

    public void setResolvedBy(String resolvedBy) {
        this.resolvedBy = resolvedBy;
    }

    public Instant getResolvedAt() {
        return resolvedAt;
    }

    public void setResolvedAt(Instant resolvedAt) {
        this.resolvedAt = resolvedAt;
    }

    public Boolean getAccepted() {
        return accepted;
    }

    public void setAccepted(Boolean accepted) {
        this.accepted = accepted;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
