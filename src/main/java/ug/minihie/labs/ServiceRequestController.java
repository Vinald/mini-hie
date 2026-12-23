package ug.minihie.labs;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
public class ServiceRequestController {

    private final ServiceRequestService serviceRequestService;

    public ServiceRequestController(ServiceRequestService serviceRequestService) {
        this.serviceRequestService = serviceRequestService;
    }

    @PostMapping("/encounters/{encounterId}/service-requests")
    public ResponseEntity<ServiceRequestResponse> create(@PathVariable UUID encounterId,
                                                             @Valid @RequestBody ServiceRequestRequest request) {
        ServiceRequestResponse response = serviceRequestService.create(encounterId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/service-requests/{id}")
    public ServiceRequestResponse getById(@PathVariable UUID id) {
        return serviceRequestService.getById(id);
    }
}
