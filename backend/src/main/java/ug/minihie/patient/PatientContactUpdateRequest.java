package ug.minihie.patient;

// Request body for PATCH /patients/{id} - the one editable field set this
// project has (see docs/DESIGN.md Stage 6). expectedVersion is the version
// the caller last read; PatientService.updateContact rejects the update
// if the patient has moved on since, rather than silently overwriting a
// change the caller never saw.
public record PatientContactUpdateRequest(String phone, String nationalId, long expectedVersion) {
}
