package ug.minihie.security;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

// Request body for POST /users. clinicId is required for a CLINICIAN and
// must be absent for the other roles - see UserAccountService.create.
public record CreateUserRequest(
        @NotBlank @Size(max = 64) String username,
        @NotBlank @Size(min = 8, max = 72) String password,
        @NotNull Role role,
        UUID clinicId
) {
}
