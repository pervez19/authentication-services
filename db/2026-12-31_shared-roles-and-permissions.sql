-- authentication-services, 2026-12-31 release: permissions and the Super Admin / Admin roles are shared.
--   permission.account_id NULL = shared: visible to every account, not copied any more.
--   role.account_id NULL       = shared: one Super Admin and one Admin role for all accounts (user_role links users to them).
--   role.account_id set        = custom role of that account, always code ROLE_CUSTOM.
--
-- Stop authentication-services, run this ONCE on database db-acl, then start the NEW version:
--   pg_dump -U postgres -d db-acl > before-2026-12-31.sql      (backup: steps 2-4 delete rows)
--   psql -U postgres -d db-acl -v ON_ERROR_STOP=1 -f 2026-12-31_shared-roles-and-permissions.sql
-- One transaction: if any step fails, nothing is changed. Safe to run twice.
-- A permission an account made itself (its value is not a shared one) stays that account's own.

BEGIN;

-- 1. Roles that have an account's copy get the shared permission with the same value instead.
INSERT INTO role_permission (role_id, permission_id)
SELECT DISTINCT rp.role_id, shared.id
FROM role_permission rp
JOIN permission copy ON copy.id = rp.permission_id AND copy.account_id IS NOT NULL
JOIN permission shared ON shared.account_id IS NULL AND lower(shared.value) = lower(copy.value)
WHERE NOT EXISTS (SELECT 1 FROM role_permission x WHERE x.role_id = rp.role_id AND x.permission_id = shared.id);

-- 2. Delete the copies (links first).
DELETE FROM role_permission rp USING permission copy, permission shared
WHERE rp.permission_id = copy.id AND copy.account_id IS NOT NULL
  AND shared.account_id IS NULL AND lower(shared.value) = lower(copy.value);
DELETE FROM permission copy USING permission shared
WHERE copy.account_id IS NOT NULL
  AND shared.account_id IS NULL AND lower(shared.value) = lower(copy.value);

-- 3. Permissions are read-only in the app now, so these three protect nothing any more.
DELETE FROM role_permission WHERE permission_id IN
    (SELECT id FROM permission WHERE lower(value) IN ('create-permission', 'update-permission', 'delete-permission'));
DELETE FROM permission WHERE lower(value) IN ('create-permission', 'update-permission', 'delete-permission');

-- 4. One shared Super Admin and Admin role instead of a pair per account.
ALTER TABLE role ALTER COLUMN account_id DROP NOT NULL;
ALTER TABLE role DROP CONSTRAINT IF EXISTS role_code_check;
DROP INDEX IF EXISTS role_account_super_admin_key; -- replaced by role_code_check + role_shared_code_key below

INSERT INTO role (id, uuid, created_at, updated_at, name, code, is_deleted, is_default)
SELECT nextval('role_seq'), replace(gen_random_uuid()::text, '-', ''),
       (extract(epoch FROM now()) * 1000)::BIGINT, (extract(epoch FROM now()) * 1000)::BIGINT, c.name, c.code, false, true
FROM (VALUES ('ROLE_SUPER_ADMIN', 'Super Admin'), ('ROLE_ADMIN', 'Admin')) AS c(code, name)
WHERE NOT EXISTS (SELECT 1 FROM role r WHERE r.account_id IS NULL AND r.code = c.code);

-- users move from their account's role to the shared one; a Super Admin gets both, like at signup
INSERT INTO user_role (user_id, role_id)
SELECT DISTINCT ur.user_id, shared.id
FROM user_role ur
JOIN role r ON r.id = ur.role_id AND r.is_default
JOIN role shared ON shared.account_id IS NULL AND (shared.code = r.code OR r.code = 'ROLE_SUPER_ADMIN')
WHERE NOT EXISTS (SELECT 1 FROM user_role x WHERE x.user_id = ur.user_id AND x.role_id = shared.id);

DELETE FROM user_role       WHERE role_id IN (SELECT id FROM role WHERE is_default AND account_id IS NOT NULL);
DELETE FROM role_permission WHERE role_id IN (SELECT id FROM role WHERE is_default AND account_id IS NOT NULL);
DELETE FROM role WHERE is_default AND account_id IS NOT NULL;

-- every role that is left with an account is a custom one
UPDATE role SET code = 'ROLE_CUSTOM' WHERE account_id IS NOT NULL;
ALTER TABLE role ADD CONSTRAINT role_code_check CHECK (
    (account_id IS NULL AND is_default AND code IN ('ROLE_SUPER_ADMIN', 'ROLE_ADMIN'))
    OR (account_id IS NOT NULL AND NOT is_default AND code = 'ROLE_CUSTOM'));
CREATE UNIQUE INDEX IF NOT EXISTS role_shared_code_key ON role (code) WHERE account_id IS NULL;

-- 5. The shared Super Admin and Admin have every shared permission.
INSERT INTO role_permission (role_id, permission_id)
SELECT r.id, p.id
FROM role r CROSS JOIN permission p
WHERE r.is_default AND p.account_id IS NULL
  AND NOT EXISTS (SELECT 1 FROM role_permission x WHERE x.role_id = r.id AND x.permission_id = p.id);

CREATE UNIQUE INDEX IF NOT EXISTS permission_shared_value_key ON permission (lower(value)) WHERE account_id IS NULL;

-- 6. add_permission() for new features: one shared row, linked to both shared roles. Safe to call again.
CREATE OR REPLACE FUNCTION add_permission(p_name TEXT, p_value TEXT, p_description TEXT DEFAULT NULL, p_url TEXT DEFAULT NULL)
RETURNS VOID LANGUAGE plpgsql AS $$
DECLARE
    now_ms BIGINT := (extract(epoch FROM now()) * 1000)::BIGINT;
BEGIN
    INSERT INTO permission (id, uuid, created_at, updated_at, name, value, description, url, is_deleted)
    SELECT nextval('permission_seq'), replace(gen_random_uuid()::text, '-', ''), now_ms, now_ms,
           p_name, p_value, p_description, p_url, false
    WHERE NOT EXISTS (SELECT 1 FROM permission WHERE account_id IS NULL AND lower(value) = lower(p_value));

    INSERT INTO role_permission (role_id, permission_id)
    SELECT r.id, p.id
    FROM role r
    JOIN permission p ON p.account_id IS NULL AND lower(p.value) = lower(p_value)
    WHERE r.is_default
      AND NOT EXISTS (SELECT 1 FROM role_permission rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);
END $$;

COMMIT;
