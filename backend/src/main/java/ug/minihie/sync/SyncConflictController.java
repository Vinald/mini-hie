package ug.minihie.sync;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

// Resolving sync conflicts is a records-office/admin job - same role as
// reviewing Stage 2's match queue. See docs/DESIGN.md Stage 6.
@PreAuthorize("hasAnyRole('RECORDS_OFFICER', 'ADMIN')")
@RestController
@RequestMapping("/sync/conflicts")
public class SyncConflictController {

    private final SyncConflictService syncConflictService;

    public SyncConflictController(SyncConflictService syncConflictService) {
        this.syncConflictService = syncConflictService;
    }

    @GetMapping
    public List<SyncConflictResponse> list(@RequestParam(defaultValue = "pending") String status) {
        return syncConflictService.listByStatus(SyncConflictStatus.valueOf(status.toUpperCase()));
    }

    @PostMapping("/{id}/resolve")
    public SyncConflictResponse resolve(@PathVariable UUID id, @RequestBody ResolveConflictRequest request) {
        return syncConflictService.resolve(id, request.acceptClient());
    }
}
