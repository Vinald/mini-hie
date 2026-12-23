package ug.minihie.consent;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
public class ConsentController {

    private final ConsentService consentService;

    public ConsentController(ConsentService consentService) {
        this.consentService = consentService;
    }

    @PreAuthorize("hasAnyRole('CLINICIAN', 'RECORDS_OFFICER')")
    @PostMapping("/patients/{patientId}/consents")
    public ResponseEntity<ConsentResponse> grant(@PathVariable UUID patientId, @Valid @RequestBody ConsentRequest request) {
        ConsentResponse response = consentService.grant(patientId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PreAuthorize("hasAnyRole('CLINICIAN', 'RECORDS_OFFICER')")
    @PostMapping("/consents/{consentId}/revoke")
    public ConsentResponse revoke(@PathVariable UUID consentId) {
        return consentService.revoke(consentId);
    }

    @GetMapping("/patients/{patientId}/consents")
    public List<ConsentResponse> listByPatient(@PathVariable UUID patientId) {
        return consentService.listByPatient(patientId);
    }
}
