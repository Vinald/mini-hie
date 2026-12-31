-- Lets an admin deactivate an account instead of deleting it, so audit
-- log entries that name the user still point at a real account. Existing
-- demo accounts stay active.
ALTER TABLE app_user ADD COLUMN active BOOLEAN NOT NULL DEFAULT TRUE;
