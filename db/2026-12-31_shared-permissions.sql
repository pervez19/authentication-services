-- authentication-services, 2026-12-31 release: permissions are shared by all accounts.
--   permission.account_id NULL = shared: visible to every account, not copied any more.
--   role_permission links each account's roles directly to the shared permissions.
--
-- Stop authentication-services, run this ONCE on database db-acl, then start the NEW version:
--   pg_dump -U postgres -d db-acl > before-2026-12-31.sql      (backup: steps 2 and 3 delete rows)
--   psql -U postgres -d db-acl -v ON_ERROR_STOP=1 -f 2026-12-31_shared-permissions.sql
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

-- 4. Every account's Super Admin and Admin have every shared permission.
INSERT INTO role_permission (role_id, permission_id)
SELECT r.id, p.id
FROM role r CROSS JOIN permission p
WHERE r.is_default AND p.account_id IS NULL
  AND NOT EXISTS (SELECT 1 FROM role_permission x WHERE x.role_id = r.id AND x.permission_id = p.id);

CREATE UNIQUE INDEX IF NOT EXISTS permission_shared_value_key ON permission (lower(value)) WHERE account_id IS NULL;

-- 5. add_permission() for new features: one shared row, linked to every default role. Safe to call again.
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
