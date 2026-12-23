package ug.minihie.common;

// A single consistent JSON shape for every error response, instead of
// Spring's default error body (which varies by failure type and leaks
// stack-trace-ish detail we don't want in an API response).
public record ErrorResponse(String message) {
}
