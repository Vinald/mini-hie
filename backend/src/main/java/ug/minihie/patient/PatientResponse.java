package ug.minihie.patient;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

// Shape returned for a patient on its own - used in list results and
// nested inside PatientDetailResponse. Does not include encounter history;
// that's what PatientDetailResponse adds.
public record PatientResponse(
        UUID id,
        String fhirId,
        String givenName,
        String familyName,
        LocalDate birthDate,
        Gender gender,
        String nationalId,
        String phone,
        UUID clinicId,
        Instant createdAt,
        UUID mergedIntoId,
        // A caller needs this to make a future PATCH /patients/{id} or
        // offline-queued contact edit against the version they actually
        // read - see docs/DESIGN.md Stage 6.
        long version
) {
    public static PatientResponse from(Patient patient) {
        return new PatientResponse(
                patient.getId(),
                patient.getFhirId(),
                patient.getGivenName(),
                patient.getFamilyName(),
                patient.getBirthDate(),
                patient.getGender(),
                patient.getNationalId(),
                patient.getPhone(),
                patient.getClinicId(),
                patient.getCreatedAt(),
                patient.getMergedIntoId(),
                patient.getVersion());
    }
}
