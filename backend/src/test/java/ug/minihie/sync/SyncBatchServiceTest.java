package ug.minihie.sync;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ug.minihie.encounter.EncounterClass;
import ug.minihie.encounter.EncounterResponse;
import ug.minihie.encounter.EncounterService;
import ug.minihie.encounter.EncounterStatus;
import ug.minihie.patient.Gender;
import ug.minihie.patient.Patient;
import ug.minihie.patient.PatientContactUpdateRequest;
import ug.minihie.patient.PatientRepository;
import ug.minihie.patient.PatientResponse;
import ug.minihie.patient.PatientService;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

// EncounterService/PatientService are mocked rather than exercised for
// real - this tests SyncBatchService's own job: idempotency (does
// resubmitting skip reapplying) and conflict detection (does a stale
// expectedVersion get queued instead of applied). The actual clinic-match
// and version-comparison logic lives in those services and is tested in
// their own test classes - see docs/DESIGN.md Stage 6.
@ExtendWith(MockitoExtension.class)
class SyncBatchServiceTest {

    @Mock
    private SyncOperationLedgerRepository ledgerRepository;
    @Mock
    private SyncConflictRepository conflictRepository;
    @Mock
    private PatientRepository patientRepository;
    @Mock
    private PatientService patientService;
    @Mock
    private EncounterService encounterService;

    private SyncBatchService service;

    @BeforeEach
    void setUp() {
        service = new SyncBatchService(ledgerRepository, conflictRepository, patientRepository, patientService, encounterService);
    }

    @Test
    void aNewCreateEncounterOperationIsApplied() {
        UUID patientId = UUID.randomUUID();
        UUID clinicId = UUID.randomUUID();
        UUID encounterId = UUID.randomUUID();

        SyncOperationRequest op = createEncounterOp("key-1", patientId, clinicId);

        when(ledgerRepository.findByIdempotencyKey("key-1")).thenReturn(Optional.empty());
        when(encounterService.create(eq(patientId), any())).thenReturn(new EncounterResponse(
                encounterId, null, patientId, clinicId, EncounterStatus.FINISHED, EncounterClass.AMBULATORY,
                Instant.now(), null, "offline visit"));

        SyncBatchResponse response = service.process(new SyncBatchRequest(List.of(op)));

        assertEquals(SyncOperationOutcome.APPLIED, response.results().get(0).outcome());
        assertEquals(encounterId, response.results().get(0).resultId());
        verify(ledgerRepository).save(any());
    }

    @Test
    void resubmittingTheSameIdempotencyKeyDoesNotReapply() {
        UUID resultId = UUID.randomUUID();
        SyncOperationLedger existing = new SyncOperationLedger(
                UUID.randomUUID(), "key-1", SyncOperationType.CREATE_ENCOUNTER, SyncOperationStatus.APPLIED, resultId, Instant.now());

        when(ledgerRepository.findByIdempotencyKey("key-1")).thenReturn(Optional.of(existing));

        SyncOperationRequest op = createEncounterOp("key-1", UUID.randomUUID(), UUID.randomUUID());
        SyncBatchResponse response = service.process(new SyncBatchRequest(List.of(op)));

        assertEquals(SyncOperationOutcome.ALREADY_APPLIED, response.results().get(0).outcome());
        assertEquals(resultId, response.results().get(0).resultId());
        verifyNoInteractions(encounterService);
    }

    @Test
    void aStaleVersionOnUpsertPatientContactIsQueuedAsAConflictNotApplied() {
        UUID patientId = UUID.randomUUID();
        Patient current = new Patient(patientId, "Amina", "Okello", LocalDate.of(1990, 4, 12),
                Gender.FEMALE, null, "+256700000000", UUID.randomUUID(), Instant.now());
        // current.version defaults to 0 via JPA @Version - the operation
        // below claims it last saw version 5, which is newer than what
        // actually exists, simulating the device being behind, but the
        // real scenario is the opposite: the op is stale relative to a
        // version that has since moved past it. Either direction is a
        // mismatch PatientService.updateContact rejects the same way.
        SyncOperationRequest op = upsertContactOp("key-2", patientId, 5L, "+256799999999", null);

        when(ledgerRepository.findByIdempotencyKey("key-2")).thenReturn(Optional.empty());
        when(patientService.updateContact(eq(patientId), any()))
                .thenThrow(new IllegalStateException("patient " + patientId + " was modified since version 5"));
        when(patientRepository.findById(patientId)).thenReturn(Optional.of(current));

        SyncBatchResponse response = service.process(new SyncBatchRequest(List.of(op)));

        assertEquals(SyncOperationOutcome.CONFLICT, response.results().get(0).outcome());

        ArgumentCaptor<SyncConflict> captor = ArgumentCaptor.forClass(SyncConflict.class);
        verify(conflictRepository).save(captor.capture());
        assertEquals(patientId, captor.getValue().getPatientId());
        assertEquals(5L, captor.getValue().getExpectedVersion());
        assertEquals(0L, captor.getValue().getServerCurrentVersion());
    }

    @Test
    void aMatchingVersionOnUpsertPatientContactIsApplied() {
        UUID patientId = UUID.randomUUID();
        SyncOperationRequest op = upsertContactOp("key-3", patientId, 0L, "+256799999999", null);

        when(ledgerRepository.findByIdempotencyKey("key-3")).thenReturn(Optional.empty());
        when(patientService.updateContact(eq(patientId), any())).thenReturn(
                new PatientResponse(patientId, null, "Amina", "Okello", LocalDate.of(1990, 4, 12), Gender.FEMALE,
                        null, "+256799999999", UUID.randomUUID(), Instant.now(), null, 1L));

        SyncBatchResponse response = service.process(new SyncBatchRequest(List.of(op)));

        assertEquals(SyncOperationOutcome.APPLIED, response.results().get(0).outcome());
        verifyNoInteractions(conflictRepository);
    }

    private SyncOperationRequest createEncounterOp(String key, UUID patientId, UUID clinicId) {
        return new SyncOperationRequest(key, SyncOperationType.CREATE_ENCOUNTER, Instant.now(),
                patientId, clinicId, EncounterStatus.FINISHED, EncounterClass.AMBULATORY,
                Instant.now(), null, "offline visit", null, null, null);
    }

    private SyncOperationRequest upsertContactOp(String key, UUID patientId, long expectedVersion, String phone, String nationalId) {
        return new SyncOperationRequest(key, SyncOperationType.UPSERT_PATIENT_CONTACT, Instant.now(),
                patientId, null, null, null, null, null, null, expectedVersion, phone, nationalId);
    }
}
