-- Created now, even though Stage 1 barely uses it, so Stage 2 (matching
-- across clinics) doesn't need its own migration just to add a second
-- clinic to test against.
--
-- MySQL has no native UUID type, so ids are stored as CHAR(36) - the app
-- generates the UUID in Java and sends it as a string; MySQL just stores it.
CREATE TABLE clinic (
    id CHAR(36) PRIMARY KEY,
    name VARCHAR(255) NOT NULL
);
