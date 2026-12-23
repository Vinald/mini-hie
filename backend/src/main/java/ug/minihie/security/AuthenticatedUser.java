package ug.minihie.security;

import java.util.UUID;

// What JwtAuthenticationFilter puts into the SecurityContext as the
// request's principal, decoded straight from the JWT's claims - no
// database lookup needed on every request, since the token itself already
// carries everything authorization decisions need.
public record AuthenticatedUser(String username, Role role, UUID clinicId) {
}
