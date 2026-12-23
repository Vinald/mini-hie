package ug.minihie.condition;

import jakarta.validation.constraints.NotBlank;

// Request body for POST /encounters/{id}/conditions. Only the code is
// taken from the caller - icdDisplay is looked up server-side from
// icd_code, so a caller can't record a diagnosis with a code that doesn't
// exist or a display text that doesn't match it.
public record ConditionRequest(@NotBlank String icdCode) {
}
