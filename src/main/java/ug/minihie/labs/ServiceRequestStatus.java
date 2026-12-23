package ug.minihie.labs;

// Mirrors FHIR's ServiceRequestStatus value set (trimmed to the values
// this project uses). ACTIVE moves to COMPLETED automatically once a
// final Observation lands against the order - see ObservationService.
public enum ServiceRequestStatus {
    DRAFT,
    ACTIVE,
    COMPLETED
}
