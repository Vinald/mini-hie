package ug.minihie.patient;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;

import java.time.LocalDate;
import java.util.UUID;

// Request body for POST /patients. Kept separate from the Patient entity
// so the API shape (what a caller sends) can evolve independently of how
// we store the data - e.g. nationalId/phone are optional here but the
// entity still needs real nullable columns either way.
public record PatientRegistrationRequest(
        @NotBlank String givenName,
        @NotBlank String familyName,
        @NotNull @Past LocalDate birthDate,
        @NotNull Gender gender,
        String nationalId,
        String phone,
        @NotNull UUID clinicId
) {
}
