package ug.minihie.patient;

import java.time.LocalDate;
import java.util.UUID;

// The identifying fields a reviewer needs to judge "is this the same
// person?" - embedded in the match and sync-conflict review queues so the
// UI can show names side by side instead of bare ids.
public record PatientSummary(
        UUID id,
        String givenName,
        String familyName,
        LocalDate birthDate,
        String phone,
        String nationalId,
        UUID clinicId
) {
    public static PatientSummary from(Patient patient) {
        return new PatientSummary(patient.getId(), patient.getGivenName(), patient.getFamilyName(),
                patient.getBirthDate(), patient.getPhone(), patient.getNationalId(), patient.getClinicId());
    }
}
