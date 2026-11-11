
-- Allow platform administrators to exist without
-- belonging to a specific organisation.

ALTER TABLE users
    ALTER COLUMN organisation_id DROP NOT NULL;

-- Replace the existing role constraint.

ALTER TABLE users
DROP CONSTRAINT chk_users_role;

ALTER TABLE users
    ADD CONSTRAINT chk_users_role
        CHECK (
            role IN (
                     'PLATFORM_ADMIN',
                     'ADMIN',
                     'SUPERVISOR',
                     'INTERN'
                )
            );

-- Platform administrators must not belong to
-- an individual organisation.
-- Other users must belong to an organisation.

ALTER TABLE users
    ADD CONSTRAINT chk_users_organisation_role
        CHECK (
            (role = 'PLATFORM_ADMIN' AND organisation_id IS NULL)
                OR
            (role <> 'PLATFORM_ADMIN' AND organisation_id IS NOT NULL)
            );
