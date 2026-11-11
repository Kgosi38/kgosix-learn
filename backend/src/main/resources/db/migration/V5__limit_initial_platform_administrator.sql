
-- Allow at most one PLATFORM_ADMIN account.

CREATE UNIQUE INDEX uq_users_single_platform_admin
    ON users (role)
    WHERE role = 'PLATFORM_ADMIN';
