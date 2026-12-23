package ug.minihie.coding;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

// Same role as IcdCode, for the LOINC lab-test subset seeded in
// V8__create_loinc_code_table.sql.
@Entity
@Table(name = "loinc_code")
public class LoincCode {

    @Id
    private String code;

    private String display;

    protected LoincCode() {
        // required by JPA
    }

    public String getCode() {
        return code;
    }

    public String getDisplay() {
        return display;
    }
}
