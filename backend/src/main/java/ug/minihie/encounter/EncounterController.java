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

    // Consent-guarded the same way as the patient's full history - see
    // EncounterService.getById and docs/DESIGN.md Stage 4.
    @GetMapping("/encounters/{id}")
    public EncounterResponse getById(@PathVariable UUID id) {
        return encounterService.getById(id);
    }
}
