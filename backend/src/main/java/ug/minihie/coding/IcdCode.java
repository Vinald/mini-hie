package ug.minihie.coding;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

// A single entry from the small curated ICD-10 subset seeded in
// V7__create_icd_code_table.sql - see docs/DESIGN.md Stage 3 for why this
// project doesn't load the full ~70,000-code system. Read-only from the
// app's point of view; nothing ever inserts or edits rows here at runtime.
@Entity
@Table(name = "icd_code")
public class IcdCode {

    @Id
    private String code;

    private String display;

    protected IcdCode() {
        // required by JPA
    }

    public String getCode() {
        return code;
    }

    public String getDisplay() {
        return display;
    }
}
