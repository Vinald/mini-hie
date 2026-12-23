package ug.minihie.condition;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

// A coded diagnosis recorded during an encounter. Mapped to the
// "condition_record" table, not "condition" - a name reserved closely
// enough by SQL conventions elsewhere that it's simpler to just avoid it.
// icdCode/icdDisplay are copied at creation time rather than looked up
// live - see V9__create_condition_table.sql for why.
@Entity
@Table(name = "condition_record")
public class Condition {

    @Id
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID id;

    private String fhirId;

    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID encounterId;

    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID patientId;

    private String icdCode;
    private String icdDisplay;
    private Instant recordedAt;

    protected Condition() {
        // required by JPA
    }

    public Condition(UUID id, UUID encounterId, UUID patientId, String icdCode, String icdDisplay, Instant recordedAt) {
        this.id = id;
        this.encounterId = encounterId;
        this.patientId = patientId;
        this.icdCode = icdCode;
        this.icdDisplay = icdDisplay;
        this.recordedAt = recordedAt;
    }

    public UUID getId() {
        return id;
    }

    public String getFhirId() {
        return fhirId;
    }

    public void setFhirId(String fhirId) {
        this.fhirId = fhirId;
    }

    public UUID getEncounterId() {
        return encounterId;
    }

    public UUID getPatientId() {
        return patientId;
    }

    public String getIcdCode() {
        return icdCode;
    }

    public String getIcdDisplay() {
        return icdDisplay;
    }

    public Instant getRecordedAt() {
        return recordedAt;
    }
}
