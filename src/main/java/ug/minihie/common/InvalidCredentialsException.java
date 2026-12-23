package ug.minihie.common;

// Thrown by AuthController on a bad username or password. Deliberately
// the same message either way ("invalid username or password") rather
// than distinguishing "unknown user" from "wrong password" - telling an
// attacker which one it got wrong is a real information leak, however
// small the stakes are for a personal project. Lives in common rather
// than security, matching NotFoundException - both are generic
// request-rejection types, not Stage 4-specific plumbing.
public class InvalidCredentialsException extends RuntimeException {

    public InvalidCredentialsException() {
        super("invalid username or password");
    }
}
