package ug.minihie.encounter;

import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.UUID;

// Request body for POST /patients/{patientId}/encounters. clinicId is
// explicit (not inherited from the patient's registering clinic) because
// a visit can happen at a different clinic than the one that first
// registered the patient - that cross-clinic case is the whole point of
// this project (see docs/DESIGN.md's "the idea").
public record EncounterRequest(
        @NotNull UUID clinicId,
        @NotNull EncounterStatus status,
        @NotNull EncounterClass encounterClass,
        @NotNull Instant startedAt,
        Instant endedAt,
        String reasonText
) {
}
