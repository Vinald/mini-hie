package ug.minihie.encounter;

// Mirrors FHIR's EncounterStatus value set (trimmed to the values this
// project actually uses - FHIR defines a few more, like "cancelled").
// Stored in the DB as the enum name (e.g. "IN_PROGRESS"); EncounterFhirMapper
// converts to/from FHIR's own hyphenated code ("in-progress") at the FHIR
// boundary, since Java enum constants can't contain hyphens.
public enum EncounterStatus {
    PLANNED,
    IN_PROGRESS,
    FINISHED
}
