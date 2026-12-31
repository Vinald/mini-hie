package ug.minihie.patient;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

// Our own record of a patient, kept in Postgres. A mirrored FHIR Patient
// resource is created on the HAPI server by PatientService, and its id is
// stored back here in fhirId - this entity is the source of truth, FHIR is
// the interoperability layer on top of it, not the other way round.
@Entity
@Table(name = "patient")
public class Patient {

    @Id
    // Forces CHAR(36) storage to match the migration - see Clinic.id for
    // why this is needed on every UUID column under MySQL.
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID id;

    // Null until a matching FHIR Patient resource has been created on the
    // HAPI server. See PatientService.register().
    private String fhirId;

    private String givenName;
    private String familyName;
    private LocalDate birthDate;

    @Enumerated(EnumType.STRING)
    private Gender gender;

    // Nullable on purpose - see docs/DESIGN.md Stage 2 for why a missing
    // national ID or a phone shared across a household is the normal case
    // here, not an edge case.
    private String nationalId;
    private String phone;

    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID clinicId;
    private Instant createdAt;

    // Null unless this patient lost a Stage 2 duplicate-merge decision, in
    // which case it points at the surviving patient. Never hard-deleted -
    // see V5__create_match_candidate_table.sql for why.
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID mergedIntoId;

    // Hibernate bumps this automatically on every save - never set
    // directly. Stage 6's optimistic-concurrency check (PATCH
    // /patients/{id}, SyncBatchService's UPSERT_PATIENT_CONTACT handling)
    // compares a caller's last-seen version against this one to detect a
    // conflicting edit, rather than blindly overwriting - see
    // docs/DESIGN.md Stage 6.
    @Version
    private long version;

    protected Patient() {
        // required by JPA
    }

    public Patient(UUID id, String givenName, String familyName, LocalDate birthDate,
                    Gender gender, String nationalId, String phone, UUID clinicId, Instant createdAt) {
        this.id = id;
        this.givenName = givenName;
        this.familyName = familyName;
        this.birthDate = birthDate;
        this.gender = gender;
        this.nationalId = nationalId;
        this.phone = phone;
        this.clinicId = clinicId;
        this.createdAt = createdAt;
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

    public String getGivenName() {
        return givenName;
    }

    public String getFamilyName() {
        return familyName;
    }

    public LocalDate getBirthDate() {
        return birthDate;
    }

    public Gender getGender() {
        return gender;
    }

    public String getNationalId() {
        return nationalId;
    }

    public String getPhone() {
        return phone;
    }

    public UUID getClinicId() {
        return clinicId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public UUID getMergedIntoId() {
        return mergedIntoId;
    }

    public void setMergedIntoId(UUID mergedIntoId) {
        this.mergedIntoId = mergedIntoId;
    }

    public long getVersion() {
        return version;
    }

    // Only ever used by Stage 6's contact-update path (PATCH
    // /patients/{id} and the sync batch processor) - every other write in
    // this project only ever creates new rows.
    public void updateContact(String phone, String nationalId) {
        this.phone = phone;
        this.nationalId = nationalId;
    }
}
