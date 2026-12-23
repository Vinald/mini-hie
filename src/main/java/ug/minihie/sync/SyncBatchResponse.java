package ug.minihie.sync;

import java.util.List;

public record SyncBatchResponse(List<SyncOperationResult> results) {
}
