package ug.minihie.clinic;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.UUID;

// A clinic that can register patients and record visits. Deliberately
// minimal in Stage 1 - it exists mainly so Stage 2 has a second clinic to
// test "patient visits Clinic A, then Clinic B" against, without needing
// its own migration at that point.
@Entity
@Table(name = "clinic")
public class Clinic {

    @Id
    // Hibernate's default UUID mapping is a binary column; this forces
    // CHAR(36) to match the migration, since MySQL has no native UUID type.
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID id;

    private String name;

    // Null until someone points this project at a real DHIS2 instance and
    // fills in that instance's own org unit id for this clinic - see
    // docs/DESIGN.md Stage 5.
    //
    // Explicit column name: Hibernate's camelCase-to-snake_case naming
    // strategy doesn't insert an underscore between a digit and the
    // following uppercase letter, so "dhis2OrgUnitId" was mapped to
    // "dhis2org_unit_id" instead of the migration's "dhis2_org_unit_id" -
    // same class of bug as MatchCandidate.patientAId/patientBId.
    @Column(name = "dhis2_org_unit_id")
    private String dhis2OrgUnitId;

    protected Clinic() {
        // required by JPA
    }

    public Clinic(UUID id, String name) {
        this.id = id;
        this.name = name;
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDhis2OrgUnitId() {
        return dhis2OrgUnitId;
    }
}
