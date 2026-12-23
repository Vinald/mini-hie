package ug.minihie.labs;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

// A lab result, linked to the order it answers via serviceRequestId - see
// V11__create_observation_table.sql. Exactly one of valueQuantity or
// valueString is set, depending on whether the result is numeric
// (hemoglobin level) or qualitative (malaria rapid test: positive/negative).
@Entity
@Table(name = "observation")
public class Observation {

    @Id
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID id;

    private String fhirId;

    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID serviceRequestId;

    private Double valueQuantity;
    private String valueUnit;
    private String valueString;

    @Enumerated(EnumType.STRING)
    private ObservationStatus status;

    private Instant resultedAt;

    protected Observation() {
        // required by JPA
    }

    public Observation(UUID id, UUID serviceRequestId, Double valueQuantity, String valueUnit,
                        String valueString, ObservationStatus status, Instant resultedAt) {
        this.id = id;
        this.serviceRequestId = serviceRequestId;
        this.valueQuantity = valueQuantity;
        this.valueUnit = valueUnit;
        this.valueString = valueString;
        this.status = status;
        this.resultedAt = resultedAt;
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

    public UUID getServiceRequestId() {
        return serviceRequestId;
    }

    public Double getValueQuantity() {
        return valueQuantity;
    }

    public String getValueUnit() {
        return valueUnit;
    }

    public String getValueString() {
        return valueString;
    }

    public ObservationStatus getStatus() {
        return status;
    }

    public Instant getResultedAt() {
        return resultedAt;
    }
}
