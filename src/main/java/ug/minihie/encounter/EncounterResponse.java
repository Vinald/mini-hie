package ug.minihie.encounter;

import java.time.Instant;
import java.util.UUID;

public record EncounterResponse(
        UUID id,
        String fhirId,
        UUID patientId,
        UUID clinicId,
        EncounterStatus status,
        EncounterClass encounterClass,
        Instant startedAt,
        Instant endedAt,
        String reasonText
) {
    public static EncounterResponse from(Encounter encounter) {
        return new EncounterResponse(
                encounter.getId(),
                encounter.getFhirId(),
                encounter.getPatientId(),
                encounter.getClinicId(),
                encounter.getStatus(),
                encounter.getEncounterClass(),
                encounter.getStartedAt(),
                encounter.getEndedAt(),
                encounter.getReasonText());
    }
}
