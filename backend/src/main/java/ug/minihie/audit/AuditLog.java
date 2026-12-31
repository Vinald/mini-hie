package ug.minihie.audit;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

// One row per security-relevant action - see docs/DESIGN.md Stage 4.
// username/role are copied in rather than referencing the User who
// performed the action; see V14__create_audit_log_table.sql for why.
@Entity
@Table(name = "audit_log")
public class AuditLog {

    @Id
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID id;

    private Instant occurredAt;
    private String username;
    private String role;
    private String action;

    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID patientId;

    private String details;

    protected AuditLog() {
        // required by JPA
    }

    public AuditLog(UUID id, Instant occurredAt, String username, String role,
                     String action, UUID patientId, String details) {
        this.id = id;
        this.occurredAt = occurredAt;
        this.username = username;
        this.role = role;
        this.action = action;
        this.patientId = patientId;
        this.details = details;
    }

    public UUID getId() {
        return id;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }

    public String getUsername() {
        return username;
    }

    public String getRole() {
        return role;
    }

    public String getAction() {
        return action;
    }

    public UUID getPatientId() {
        return patientId;
    }

    public String getDetails() {
        return details;
    }
}
