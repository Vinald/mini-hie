package ug.minihie.matching;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

// Reviewing Stage 2's match queue is a records-office/admin job - a
// clinician doesn't get to see or decide on duplicate-patient merges
// across the whole system, only their own clinic's work.
@PreAuthorize("hasAnyRole('RECORDS_OFFICER', 'ADMIN')")
@RestController
@RequestMapping("/match-candidates")
public class MatchCandidateController {

    private final MatchCandidateService matchCandidateService;

    public MatchCandidateController(MatchCandidateService matchCandidateService) {
        this.matchCandidateService = matchCandidateService;
    }

    // Matches docs/DESIGN.md's documented GET /match-candidates?status=pending
    // contract. Defaults to pending since that's the only status a
    // reviewer ever needs to act on - confirmed/rejected are just history.
    @GetMapping
    public List<MatchCandidateResponse> list(@RequestParam(defaultValue = "pending") String status) {
        return matchCandidateService.listByStatus(MatchCandidateStatus.valueOf(status.toUpperCase()));
    }

    @PostMapping("/{id}/confirm")
    public MatchCandidateResponse confirm(@PathVariable UUID id, @RequestBody(required = false) ReviewDecisionRequest request) {
        return matchCandidateService.confirm(id, request != null ? request : new ReviewDecisionRequest(null));
    }

    @PostMapping("/{id}/reject")
    public MatchCandidateResponse reject(@PathVariable UUID id, @RequestBody(required = false) ReviewDecisionRequest request) {
        return matchCandidateService.reject(id, request != null ? request : new ReviewDecisionRequest(null));
    }
}
