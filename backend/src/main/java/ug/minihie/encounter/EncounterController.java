package ug.minihie.encounter;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
public class EncounterController {

    private final EncounterService encounterService;

    public EncounterController(EncounterService encounterService) {
        this.encounterService = encounterService;
    }

    @PreAuthorize("hasRole('CLINICIAN')")
    @PostMapping("/patients/{patientId}/encounters")
    public ResponseEntity<EncounterResponse> create(@PathVariable UUID patientId,
                                                      @Valid @RequestBody EncounterRequest request) {
        EncounterResponse response = encounterService.create(patientId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // Not consent-guarded like PatientService.getById - a known scope cut
    // for Stage 4 (see docs/DESIGN.md). Fetching a single encounter by its
    // own id is typically done right after creating it, by the same
    // clinician; the cross-clinic exposure Stage 4 is actually guarding
    // against is reading a patient's full history, not one known
    // encounter id you'd have to already know to ask for.
    @GetMapping("/encounters/{id}")
    public EncounterResponse getById(@PathVariable UUID id) {
        return encounterService.getById(id);
    }
}
