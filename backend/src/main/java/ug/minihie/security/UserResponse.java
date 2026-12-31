package ug.minihie.security;

import java.util.UUID;

// Never includes the password hash.
public record UserResponse(UUID id, String username, Role role, UUID clinicId, boolean active) {

    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getUsername(), user.getRole(), user.getClinicId(), user.isActive());
    }
}
