package ug.minihie.matching;

// Request body for confirming or rejecting a match candidate. No auth yet
// (see docs/PLAN.md Stage 1's open decision on auth), so reviewedBy is a
// free-text name rather than an authenticated user id.
public record ReviewDecisionRequest(String reviewedBy) {
}
