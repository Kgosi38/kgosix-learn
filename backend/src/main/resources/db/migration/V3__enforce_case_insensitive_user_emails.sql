
-- Prevent duplicate email addresses regardless of letter case.
-- This also prevents emails containing only whitespace.

ALTER TABLE users
    ADD CONSTRAINT chk_users_email_not_blank
        CHECK (length(btrim(email)) > 0);

-- Ensure all stored email addresses are lowercase and trimmed.

ALTER TABLE users
    ADD CONSTRAINT chk_users_email_normalized
        CHECK (
            email = lower(btrim(email))
            );

-- Enforce case-insensitive uniqueness at database level.

CREATE UNIQUE INDEX uq_users_email_case_insensitive
    ON users (lower(email));
