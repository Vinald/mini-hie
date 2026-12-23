-- Created now, even though Stage 1 barely uses it, so Stage 2 (matching
-- across clinics) doesn't need its own migration just to add a second
-- clinic to test against.
CREATE TABLE clinic (
    id UUID PRIMARY KEY,
    name VARCHAR(255) NOT NULL
);
