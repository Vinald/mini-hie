package ug.minihie.encounter;

// Mirrors FHIR's EncounterClass codes this project uses. Same
// name-vs-FHIR-code split as EncounterStatus - see that file's comment.
public enum EncounterClass {
    AMBULATORY,
    EMERGENCY,
    INPATIENT
}
