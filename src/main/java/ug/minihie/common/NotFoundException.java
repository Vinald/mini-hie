package ug.minihie.common;

// Thrown when a lookup by id (patient, clinic, encounter) finds nothing.
// GlobalExceptionHandler turns this into a 404 instead of callers having
// to check Optional.isPresent() and build a ResponseEntity by hand every time.
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }
}
