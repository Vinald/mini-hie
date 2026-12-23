package ug.minihie.labs;

// Mirrors FHIR's ObservationStatus value set (trimmed). Not a boolean
// "done" flag - CORRECTED exists because lab results get amended after
// the fact, which is a normal occurrence this project models on purpose.
public enum ObservationStatus {
    PRELIMINARY,
    FINAL,
    CORRECTED
}
