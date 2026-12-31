package ug.minihie.sync;

import org.springframework.stereotype.Service;
import ug.minihie.encounter.EncounterRequest;
import ug.minihie.encounter.EncounterResponse;
import ug.minihie.encounter.EncounterService;
import ug.minihie.patient.Patient;
import ug.minihie.patient.PatientContactUpdateRequest;
import ug.minihie.patient.PatientRepository;
import ug.minihie.patient.PatientResponse;
import ug.minihie.patient.PatientService;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

// Processes one offline-queued batch - see docs/DESIGN.md Stage 6. Each
// operation is handled independently: one conflicting
// UPSERT_PATIENT_CONTACT doesn't stop the rest of the batch (an
// unrelated CREATE_ENCOUNTER later in the same batch) from applying.
//
// A clinic-mismatch or missing-patient error on any one operation is
// treated as a client bug (sending ops for the wrong clinic or a bad id),
// not a sync conflict, and is allowed to fail the whole request - unlike
// a genuine version conflict, there's no sensible partial-batch recovery
// for "this request doesn't even belong to you".
@Service
public class SyncBatchService {

    private final SyncOperationLedgerRepository ledgerRepository;
    private final SyncConflictRepository conflictRepository;
    private final PatientRepository patientRepository;
    private final PatientService patientService;
    private final EncounterService encounterService;

    public SyncBatchService(SyncOperationLedgerRepository ledgerRepository, SyncConflictRepository conflictRepository,
                             PatientRepository patientRepository, PatientService patientService,
                             EncounterService encounterService) {
        this.ledgerRepository = ledgerRepository;
        this.conflictRepository = conflictRepository;
        this.patientRepository = patientRepository;
        this.patientService = patientService;
        this.encounterService = encounterService;
    }

    public SyncBatchResponse process(SyncBatchRequest request) {
        List<SyncOperationResult> results = new ArrayList<>();
        for (SyncOperationRequest operation : request.operations()) {
            results.add(processOne(operation));
        }
        return new SyncBatchResponse(results);
    }

    private SyncOperationResult processOne(SyncOperationRequest operation) {
        Optional<SyncOperationLedger> existing = ledgerRepository.findByIdempotencyKey(operation.idempotencyKey());
        if (existing.isPresent()) {
            SyncOperationLedger ledger = existing.get();
            SyncOperationOutcome outcome = ledger.getStatus() == SyncOperationStatus.APPLIED
                    ? SyncOperationOutcome.ALREADY_APPLIED
                    : SyncOperationOutcome.CONFLICT;
            return new SyncOperationResult(operation.idempotencyKey(), outcome, ledger.getResultEntityId(),
                    "already processed at " + ledger.getAppliedAt());
        }

        return switch (operation.type()) {
            case CREATE_ENCOUNTER -> applyCreateEncounter(operation);
            case UPSERT_PATIENT_CONTACT -> applyUpsertPatientContact(operation);
        };
    }

    private SyncOperationResult applyCreateEncounter(SyncOperationRequest operation) {
        EncounterRequest encounterRequest = new EncounterRequest(
                operation.clinicId(), operation.status(), operation.encounterClass(),
                operation.startedAt(), operation.endedAt(), operation.reasonText());

        EncounterResponse encounter = encounterService.create(operation.patientId(), encounterRequest);

        recordLedger(operation.idempotencyKey(), SyncOperationType.CREATE_ENCOUNTER, SyncOperationStatus.APPLIED, encounter.id());

        return new SyncOperationResult(operation.idempotencyKey(), SyncOperationOutcome.APPLIED, encounter.id(), "encounter created");
    }

    private SyncOperationResult applyUpsertPatientContact(SyncOperationRequest operation) {
        PatientContactUpdateRequest updateRequest = new PatientContactUpdateRequest(
                operation.phone(), operation.nationalId(), operation.expectedVersion());

        try {
            PatientResponse updated = patientService.updateContact(operation.patientId(), updateRequest);

            recordLedger(operation.idempotencyKey(), SyncOperationType.UPSERT_PATIENT_CONTACT,
                    SyncOperationStatus.APPLIED, updated.id());

            return new SyncOperationResult(operation.idempotencyKey(), SyncOperationOutcome.APPLIED, updated.id(), "patient contact updated");
        } catch (IllegalStateException staleVersion) {
            // PatientService.updateContact already did the version
            // comparison and rejected it - this is the real conflict
            // scenario Stage 6 exists for. Queue it for human review
            // instead of letting the exception fail the whole batch.
            Patient current = patientRepository.findById(operation.patientId()).orElseThrow();

            SyncConflict conflict = new SyncConflict(
                    UUID.randomUUID(), operation.patientId(), operation.idempotencyKey(),
                    operation.expectedVersion(), current.getVersion(),
                    operation.phone(), operation.nationalId(), operation.recordedAt(), Instant.now());
            conflictRepository.save(conflict);

            recordLedger(operation.idempotencyKey(), SyncOperationType.UPSERT_PATIENT_CONTACT,
                    SyncOperationStatus.CONFLICTED, conflict.getId());

            return new SyncOperationResult(operation.idempotencyKey(), SyncOperationOutcome.CONFLICT, conflict.getId(),
                    "patient version moved on - queued for review");
        }
    }

    private void recordLedger(String idempotencyKey, SyncOperationType type, SyncOperationStatus status, UUID resultEntityId) {
        ledgerRepository.save(new SyncOperationLedger(UUID.randomUUID(), idempotencyKey, type, status, resultEntityId, Instant.now()));
    }
}
