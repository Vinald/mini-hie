package ug.minihie.condition;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
public class ConditionController {

    private final ConditionService conditionService;

    public ConditionController(ConditionService conditionService) {
        this.conditionService = conditionService;
    }

    @PreAuthorize("hasRole('CLINICIAN')")
    @PostMapping("/encounters/{encounterId}/conditions")
    public ResponseEntity<ConditionResponse> create(@PathVariable UUID encounterId,
                                                       @Valid @RequestBody ConditionRequest request) {
        ConditionResponse response = conditionService.create(encounterId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/patients/{patientId}/conditions")
    public List<ConditionResponse> listByPatient(@PathVariable UUID patientId) {
        return conditionService.listByPatient(patientId);
    }
}
