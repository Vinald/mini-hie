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

// A lab order - see V10__create_service_request_table.sql for why this is
// a separate entity from Observation rather than one combined "lab test"
// row.
@Entity
@Table(name = "service_request")
public class ServiceRequest {

    @Id
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID id;

    private String fhirId;

    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID encounterId;

    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID patientId;

    private String loincCode;
    private String loincDisplay;

    @Enumerated(EnumType.STRING)
    private ServiceRequestStatus status;

    private Instant orderedAt;

    protected ServiceRequest() {
        // required by JPA
    }

    public ServiceRequest(UUID id, UUID encounterId, UUID patientId, String loincCode,
                           String loincDisplay, Instant orderedAt) {
        this.id = id;
        this.encounterId = encounterId;
        this.patientId = patientId;
        this.loincCode = loincCode;
        this.loincDisplay = loincDisplay;
        this.status = ServiceRequestStatus.ACTIVE;
        this.orderedAt = orderedAt;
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

    public String getLoincCode() {
        return loincCode;
    }

    public String getLoincDisplay() {
        return loincDisplay;
    }

    public ServiceRequestStatus getStatus() {
        return status;
    }

    public void setStatus(ServiceRequestStatus status) {
        this.status = status;
    }

    public Instant getOrderedAt() {
        return orderedAt;
    }
}
