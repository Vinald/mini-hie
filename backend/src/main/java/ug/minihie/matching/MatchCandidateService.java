package ug.minihie.matching;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ug.minihie.common.NotFoundException;
import ug.minihie.encounter.EncounterRepository;
import ug.minihie.patient.Patient;
import ug.minihie.patient.PatientRepository;
import ug.minihie.patient.PatientSummary;
import ug.minihie.security.CurrentUserProvider;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class MatchCandidateService {

    private final MatchCandidateRepository matchCandidateRepository;
    private final PatientRepository patientRepository;
    private final EncounterRepository encounterRepository;
    private final CurrentUserProvider currentUserProvider;

    public MatchCandidateService(MatchCandidateRepository matchCandidateRepository,
                                  PatientRepository patientRepository, EncounterRepository encounterRepository,
                                  CurrentUserProvider currentUserProvider) {
        this.matchCandidateRepository = matchCandidateRepository;
        this.patientRepository = patientRepository;
        this.encounterRepository = encounterRepository;
        this.currentUserProvider = currentUserProvider;
    }

    // Loads every patient the queue mentions in one query, so a reviewer
    // sees both records' names and identifiers side by side.
    public List<MatchCandidateResponse> listByStatus(MatchCandidateStatus status) {
        List<MatchCandidate> candidates = matchCandidateRepository.findByStatus(status);
        List<UUID> patientIds = candidates.stream()
                .flatMap(c -> java.util.stream.Stream.of(c.getPatientAId(), c.getPatientBId()))
                .distinct()
                .toList();
        Map<UUID, PatientSummary> patients = patientRepository.findAllById(patientIds).stream()
                .collect(Collectors.toMap(Patient::getId, PatientSummary::from, (a, b) -> a));

        return candidates.stream()
                .map(c -> MatchCandidateResponse.from(c, patients.get(c.getPatientAId()), patients.get(c.getPatientBId())))
                .toList();
    }

    // Merges the two patients a human reviewer confirmed are the same
    // person. The older record survives - picked as the rule because the
    // older registration is more likely to already have real history
    // attached to it (see docs/DESIGN.md Stage 2's merge rule).
    // Needs an active transaction because reassignPatient() below is a bulk
    // @Modifying query - those run directly against the database and
    // throw TransactionRequiredException without one, unlike a plain
    // repository.save() call which opens its own transaction implicitly.
    @Transactional
    public MatchCandidateResponse confirm(UUID candidateId) {
        MatchCandidate candidate = requirePending(candidateId);

        Patient patientA = requirePatient(candidate.getPatientAId());
        Patient patientB = requirePatient(candidate.getPatientBId());

        Patient survivor = patientA.getCreatedAt().isBefore(patientB.getCreatedAt()) ? patientA : patientB;
        Patient loser = (survivor == patientA) ? patientB : patientA;

        encounterRepository.reassignPatient(loser.getId(), survivor.getId());
        loser.setMergedIntoId(survivor.getId());
        patientRepository.save(loser);

        candidate.setStatus(MatchCandidateStatus.CONFIRMED_MATCH);
        candidate.setReviewedBy(currentUserProvider.current().username());
        candidate.setReviewedAt(Instant.now());
        matchCandidateRepository.save(candidate);

        return MatchCandidateResponse.from(candidate, PatientSummary.from(patientA), PatientSummary.from(patientB));
    }

    public MatchCandidateResponse reject(UUID candidateId) {
        MatchCandidate candidate = requirePending(candidateId);

        candidate.setStatus(MatchCandidateStatus.REJECTED);
        candidate.setReviewedBy(currentUserProvider.current().username());
        candidate.setReviewedAt(Instant.now());
        matchCandidateRepository.save(candidate);

        return MatchCandidateResponse.from(candidate,
                patientRepository.findById(candidate.getPatientAId()).map(PatientSummary::from).orElse(null),
                patientRepository.findById(candidate.getPatientBId()).map(PatientSummary::from).orElse(null));
    }

    private MatchCandidate requirePending(UUID candidateId) {
        MatchCandidate candidate = matchCandidateRepository.findById(candidateId)
                .orElseThrow(() -> new NotFoundException("match candidate not found: " + candidateId));

        if (candidate.getStatus() != MatchCandidateStatus.PENDING) {
            throw new IllegalStateException("match candidate already reviewed: " + candidateId);
        }

        return candidate;
    }

    private Patient requirePatient(UUID patientId) {
        return patientRepository.findById(patientId)
                .orElseThrow(() -> new NotFoundException("patient not found: " + patientId));
    }
}
