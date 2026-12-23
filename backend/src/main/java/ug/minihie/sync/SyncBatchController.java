package ug.minihie.sync;

import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

// A clinic submits its queued offline work here, not individual
// clinicians acting one request at a time - but authorization is still
// per-operation underneath (EncounterService/PatientService each enforce
// their own clinic-match checks), so this endpoint itself just needs
// "some clinician is submitting", same role as the rest of the clinical
// write endpoints.
@RestController
public class SyncBatchController {

    private final SyncBatchService syncBatchService;

    public SyncBatchController(SyncBatchService syncBatchService) {
        this.syncBatchService = syncBatchService;
    }

    @PreAuthorize("hasRole('CLINICIAN')")
    @PostMapping("/sync/batches")
    public SyncBatchResponse process(@Valid @RequestBody SyncBatchRequest request) {
        return syncBatchService.process(request);
    }
}
