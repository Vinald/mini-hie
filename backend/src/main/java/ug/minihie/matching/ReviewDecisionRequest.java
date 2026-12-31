package ug.minihie.matching;

// Request body for confirming or rejecting a match candidate. Predates
// Stage 4's login (see docs/DESIGN.md), so reviewedBy is a free-text name
// rather than an authenticated user id.
public record ReviewDecisionRequest(String reviewedBy) {
}
