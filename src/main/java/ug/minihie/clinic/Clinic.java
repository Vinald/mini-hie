package ug.minihie.clinic;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

// A clinic that can register patients and record visits. Deliberately
// minimal in Stage 1 - it exists mainly so Stage 2 has a second clinic to
// test "patient visits Clinic A, then Clinic B" against, without needing
// its own migration at that point.
@Entity
@Table(name = "clinic")
public class Clinic {

    @Id
    private UUID id;

    private String name;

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
}
