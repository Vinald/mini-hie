package ug.minihie.labs;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
public class ObservationController {

    private final ObservationService observationService;

    public ObservationController(ObservationService observationService) {
        this.observationService = observationService;
    }

    @PreAuthorize("hasRole('CLINICIAN')")
    @PostMapping("/service-requests/{serviceRequestId}/observations")
    public ResponseEntity<ObservationResponse> create(@PathVariable UUID serviceRequestId,
                                                          @Valid @RequestBody ObservationRequest request) {
        ObservationResponse response = observationService.create(serviceRequestId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}
