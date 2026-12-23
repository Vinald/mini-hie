-- V5 declared score as DECIMAL(4,3), but the MatchCandidate entity maps it
-- as a Java double, which Hibernate expects as a native floating-point
-- column (MySQL DOUBLE), not DECIMAL - caught by Hibernate's own schema
-- validation on startup. Fixed as a new migration rather than editing V5,
-- since V5 had already run against a real database.
ALTER TABLE match_candidate MODIFY COLUMN score DOUBLE NOT NULL;
