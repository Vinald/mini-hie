package ug.minihie.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.UUID;

// Issues and validates the JWTs login hands out. The token carries role
// and clinicId as claims so JwtAuthenticationFilter can build a complete
// AuthenticatedUser on every request without a database round trip - see
// AuthenticatedUser's comment.
@Component
public class JwtService {

    private final SecretKey signingKey;
    private final long expirationMs;

    public JwtService(@Value("${app.jwt.secret}") String secret,
                       @Value("${app.jwt.expiration-ms}") long expirationMs) {
        // HS256 needs a key of at least 256 bits (32 bytes) - the secret
        // in application.yml is a plain dev placeholder long enough to
        // satisfy that, never a real production secret.
        this.signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expirationMs = expirationMs;
    }

    public String generateToken(User user) {
        Date now = new Date();
        var builder = Jwts.builder()
                .subject(user.getUsername())
                .claim("role", user.getRole().name())
                .issuedAt(now)
                .expiration(new Date(now.getTime() + expirationMs))
                .signWith(signingKey);

        if (user.getClinicId() != null) {
            builder.claim("clinicId", user.getClinicId().toString());
        }

        return builder.compact();
    }

    // Throws JwtException (covers expiry, bad signature, malformed token)
    // on anything invalid - JwtAuthenticationFilter catches that and
    // leaves the request unauthenticated rather than rejecting outright,
    // so a bad token behaves the same as no token at all.
    public AuthenticatedUser parseToken(String token) throws JwtException {
        Claims claims = Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();

        String username = claims.getSubject();
        Role role = Role.valueOf(claims.get("role", String.class));
        String clinicIdClaim = claims.get("clinicId", String.class);
        UUID clinicId = clinicIdClaim != null ? UUID.fromString(clinicIdClaim) : null;

        return new AuthenticatedUser(username, role, clinicId);
    }
}
