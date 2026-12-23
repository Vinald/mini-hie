package ug.minihie.labs;

import jakarta.validation.constraints.NotNull;

// Request body for POST /service-requests/{id}/observations. Exactly one
// of valueQuantity or valueString must be set - ObservationService
// enforces that, since bean validation can't cleanly express "exactly one
// of these two fields" without a custom validator, which is more
// machinery than this project's purpose calls for.
public record ObservationRequest(
        Double valueQuantity,
        String valueUnit,
        String valueString,
        @NotNull ObservationStatus status
) {
}
