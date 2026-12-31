package ug.minihie.sync;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import ug.minihie.encounter.EncounterClass;
import ug.minihie.encounter.EncounterStatus;

import java.time.Instant;
import java.util.UUID;

// One queued offline operation. Deliberately one flat record covering
// both operation types rather than a polymorphic hierarchy - with only
// two kinds and a handful of fields each, Jackson polymorphic
// deserialization would be more machinery than this project's purpose
// calls for. Fields irrelevant to a given type() are simply left null;
// SyncBatchService only reads the ones that apply.
public record SyncOperationRequest(
        @NotBlank String idempotencyKey,
        @NotNull SyncOperationType type,
        // When the offline device actually performed this operation, not
        // when it finally syncs - see docs/DESIGN.md Stage 6.
        @NotNull Instant recordedAt,

        // CREATE_ENCOUNTER fields
        UUID patientId,
        UUID clinicId,
        EncounterStatus status,
        EncounterClass encounterClass,
        Instant startedAt,
        Instant endedAt,
        String reasonText,

        // UPSERT_PATIENT_CONTACT fields
        Long expectedVersion,
        String phone,
        String nationalId
) {
}
