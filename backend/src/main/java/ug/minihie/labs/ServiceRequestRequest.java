package ug.minihie.labs;

import jakarta.validation.constraints.NotBlank;

// Request body for POST /encounters/{id}/service-requests. Same pattern as
// ConditionRequest - only the code is taken from the caller, the display
// text is looked up server-side from loinc_code.
public record ServiceRequestRequest(@NotBlank String loincCode) {
}
