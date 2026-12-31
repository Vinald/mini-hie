package ug.minihie.matching;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ug.minihie.common.NotFoundException;
import ug.minihie.encounter.EncounterRepository;
import ug.minihie.patient.Gender;
import ug.minihie.patient.Patient;
import ug.minihie.patient.PatientRepository;
import ug.minihie.security.AuthenticatedUser;
import ug.minihie.security.CurrentUserProvider;
import ug.minihie.security.Role;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

// PatientRepository/EncounterRepository/MatchCandidateRepository are all
// mocked - this tests MatchCandidateService's own decisions (who survives
// a merge, what happens to a non-pending candidate), not JPA or the
// schema. See PatientMatcherTest's comment for the same reasoning.
@ExtendWith(MockitoExtension.class)
class MatchCandidateServiceTest {

    @Mock
    private MatchCandidateRepository matchCandidateRepository;
    @Mock
    private PatientRepository patientRepository;
    @Mock
    private EncounterRepository encounterRepository;
    @Mock
    private CurrentUserProvider currentUserProvider;

    private MatchCandidateService service;

    @BeforeEach
    void setUp() {
        service = new MatchCandidateService(matchCandidateRepository, patientRepository, encounterRepository, currentUserProvider);
        lenient().when(currentUserProvider.current()).thenReturn(new AuthenticatedUser("records.officer", Role.RECORDS_OFFICER, null));
    }

    @Test
    void confirmMergesLoserIntoTheOlderSurvivingPatient() {
        Instant earlier = Instant.now().minus(10, ChronoUnit.DAYS);
        Instant later = Instant.now();

        Patient older = patient(earlier);
        Patient newer = patient(later);

        MatchCandidate candidate = new MatchCandidate(UUID.randomUUID(), newer.getId(), older.getId(),
                0.9, "familyName=0.95", Instant.now());

        when(matchCandidateRepository.findById(candidate.getId())).thenReturn(Optional.of(candidate));
        when(patientRepository.findById(older.getId())).thenReturn(Optional.of(older));
        when(patientRepository.findById(newer.getId())).thenReturn(Optional.of(newer));

        service.confirm(candidate.getId());

        // The older record survives - see MatchCandidateService.confirm's
        // comment on why.
        verify(encounterRepository).reassignPatient(newer.getId(), older.getId());

        ArgumentCaptor<Patient> savedPatient = ArgumentCaptor.forClass(Patient.class);
        verify(patientRepository).save(savedPatient.capture());
        assertEquals(older.getId(), savedPatient.getValue().getMergedIntoId());
        assertEquals(newer.getId(), savedPatient.getValue().getId());

        assertEquals(MatchCandidateStatus.CONFIRMED_MATCH, candidate.getStatus());
        assertEquals("records.officer", candidate.getReviewedBy());
    }

    @Test
    void confirmingAnAlreadyReviewedCandidateThrows() {
        MatchCandidate candidate = new MatchCandidate(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                0.9, "familyName=0.95", Instant.now());
        candidate.setStatus(MatchCandidateStatus.REJECTED);

        when(matchCandidateRepository.findById(candidate.getId())).thenReturn(Optional.of(candidate));

        assertThrows(IllegalStateException.class,
                () -> service.confirm(candidate.getId()));

        verifyNoInteractions(encounterRepository);
    }

    @Test
    void confirmingAMissingCandidateThrowsNotFound() {
        UUID missingId = UUID.randomUUID();
        when(matchCandidateRepository.findById(missingId)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class,
                () -> service.confirm(missingId));
    }

    @Test
    void rejectMarksTheCandidateRejectedWithoutTouchingPatients() {
        MatchCandidate candidate = new MatchCandidate(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                0.6, "familyName=0.70", Instant.now());

        when(matchCandidateRepository.findById(candidate.getId())).thenReturn(Optional.of(candidate));

        service.reject(candidate.getId());

        assertEquals(MatchCandidateStatus.REJECTED, candidate.getStatus());
        assertEquals("records.officer", candidate.getReviewedBy());
        // Patients are only read (for the response's names), never changed.
        verify(patientRepository, never()).save(any());
        verifyNoInteractions(encounterRepository);
    }

    private Patient patient(Instant createdAt) {
        return new Patient(UUID.randomUUID(), "Amina", "Okello", java.time.LocalDate.of(1990, 4, 12),
                Gender.FEMALE, null, null, UUID.randomUUID(), createdAt);
    }
}
