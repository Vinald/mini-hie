package ug.minihie.sync;

import jakarta.validation.constraints.NotNull;

public record ResolveConflictRequest(@NotNull Boolean acceptClient) {
}
