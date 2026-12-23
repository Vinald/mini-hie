package ug.minihie.security;

import java.util.UUID;

public record LoginResponse(String token, Role role, UUID clinicId) {
}
