package ug.minihie.patient;

// Mirrors FHIR's AdministrativeGender value set exactly, so mapping to/from
// a FHIR Patient resource later (see ug.minihie.fhir) is a 1:1 translation
// instead of needing a lookup table.
public enum Gender {
    MALE,
    FEMALE,
    OTHER,
    UNKNOWN
}
