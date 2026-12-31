package ug.minihie.encounter;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

// A single visit by a patient to a clinic. Kept separate from Patient so a
// patient can have many encounters, and separate from any future
// Condition/ServiceRequest (Stage 3) since those happen *during* an
// encounter rather than being part of what an encounter is.
@Entity
@Table(name = "encounter")
public class Encounter {

    @Id
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID id;

    // Null until mirrored as a FHIR Encounter resource on the HAPI server.
    private String fhirId;

    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID patientId;

    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID clinicId;

    @Enumerated(EnumType.STRING)
    private EncounterStatus status;

    @Enumerated(EnumType.STRING)
    private EncounterClass encounterClass;

    private Instant startedAt;
    private Instant endedAt;

    // Free text for now - see Stage 3 in docs/DESIGN.md for why this stays
    // even after diagnoses become coded.
    private String reasonText;

    protected Encounter() {
        // required by JPA
    }

    public Encounter(UUID id, UUID patientId, UUID clinicId, EncounterStatus status,
                      EncounterClass encounterClass, Instant startedAt, Instant endedAt, String reasonText) {
        this.id = id;
        this.patientId = patientId;
        this.clinicId = clinicId;
        this.status = status;
        this.encounterClass = encounterClass;
        this.startedAt = startedAt;
        this.endedAt = endedAt;
        this.reasonText = reasonText;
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

    public UUID getPatientId() {
        return patientId;
    }

    public UUID getClinicId() {
        return clinicId;
    }

    public EncounterStatus getStatus() {
        return status;
    }

    public EncounterClass getEncounterClass() {
        return encounterClass;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public Instant getEndedAt() {
        return endedAt;
    }

    public String getReasonText() {
        return reasonText;
    }
}
