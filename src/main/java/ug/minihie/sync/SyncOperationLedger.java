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

// One row per operation ever submitted through POST /sync/batches, keyed
// by the client's own idempotencyKey - see
// V19__create_sync_operation_ledger_table.sql for why this exists:
// resubmitting the same batch after a dropped connection must not
// double-apply anything.
@Entity
@Table(name = "sync_operation_ledger")
public class SyncOperationLedger {

    @Id
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID id;

    private String idempotencyKey;

    @Enumerated(EnumType.STRING)
    private SyncOperationType operationType;

    @Enumerated(EnumType.STRING)
    private SyncOperationStatus status;

    // The id of whatever this operation created/updated (an encounter id,
    // a patient id) - returned on a repeat submission so the client can
    // still see what happened, even though nothing was applied again.
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID resultEntityId;

    private Instant appliedAt;

    protected SyncOperationLedger() {
        // required by JPA
    }

    public SyncOperationLedger(UUID id, String idempotencyKey, SyncOperationType operationType,
                                SyncOperationStatus status, UUID resultEntityId, Instant appliedAt) {
        this.id = id;
        this.idempotencyKey = idempotencyKey;
        this.operationType = operationType;
        this.status = status;
        this.resultEntityId = resultEntityId;
        this.appliedAt = appliedAt;
    }

    public UUID getId() {
        return id;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public SyncOperationType getOperationType() {
        return operationType;
    }

    public SyncOperationStatus getStatus() {
        return status;
    }

    public UUID getResultEntityId() {
        return resultEntityId;
    }

    public Instant getAppliedAt() {
        return appliedAt;
    }
}
