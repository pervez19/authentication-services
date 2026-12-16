-- authentication-services, 2026-12-16 release. Replaces the four separate scripts of that day.
--   1. company        -> account_details (rename only; account ids and users.account_id unchanged)
--   2. user_profile   -> one per user; address/signature/NID/birth-registration fields removed
--   3. address        -> plain text column account_details.address; address/division/district/upazila dropped
--   4. roles/permissions belong to an account (multi-tenant); fixed role types
--      ROLE_SUPER_ADMIN / ROLE_ADMIN / ROLE_MODERATOR; function add_permission() for new features
--
-- Run ONCE on database db-acl BEFORE starting the new authentication-services version
-- (the schema is not auto-updated: spring.jpa.hibernate.ddl-auto = none).
--   pg_dump -U postgres -d db-acl > before-2026-12-16.sql      (backup: steps 2-4 delete data)
--   psql -U postgres -d db-acl -f 2026-12-16_accounts-profiles-roles.sql
-- One transaction: if any step fails, nothing is changed.
-- Needs PostgreSQL 13+ (gen_random_uuid). Ids come from <table>_seq (Hibernate GenerationType.AUTO, increment 50).

BEGIN;

-- ============================================================================================
-- 1. company -> account_details
-- ============================================================================================
ALTER TABLE company RENAME TO account_details;

-- ============================================================================================
-- 2. user_profile: exactly one per user
-- ============================================================================================
CREATE SEQUENCE IF NOT EXISTS user_profile_seq START WITH 1 INCREMENT BY 50;

CREATE TABLE IF NOT EXISTS user_profile (
    id          BIGINT PRIMARY KEY,
    uuid        VARCHAR(255),
    created_by  BIGINT,
    created_at  BIGINT NOT NULL,
    updated_by  BIGINT,
    updated_at  BIGINT NOT NULL,
    user_id     BIGINT NOT NULL REFERENCES users (id),
    image_url   VARCHAR(255),
    birth_date  BIGINT,
    gender      VARCHAR(255),
    religion    VARCHAR(255),
    is_deleted  BOOLEAN
);

-- if the table already existed: drop the removed columns (must happen before the address table goes)
ALTER TABLE user_profile
    DROP COLUMN IF EXISTS permanent_address_id,
    DROP COLUMN IF EXISTS present_address_id,
    DROP COLUMN IF EXISTS signature_url,
    DROP COLUMN IF EXISTS nid,
    DROP COLUMN IF EXISTS birth_registration_number;

-- one profile per user: profiles without a user are invalid, extra ones per user are removed
DELETE FROM user_profile WHERE user_id IS NULL;
DELETE FROM user_profile p USING user_profile newer
WHERE p.user_id = newer.user_id AND p.id < newer.id;
ALTER TABLE user_profile ALTER COLUMN user_id SET NOT NULL;
CREATE UNIQUE INDEX IF NOT EXISTS user_profile_user_id_key ON user_profile (user_id);

-- empty profile for every existing user that has none
INSERT INTO user_profile (id, uuid, created_at, updated_at, user_id, is_deleted)
SELECT nextval('user_profile_seq'), replace(gen_random_uuid()::text, '-', ''),
       (extract(epoch FROM now()) * 1000)::BIGINT, (extract(epoch FROM now()) * 1000)::BIGINT,
       u.id, false
FROM users u
WHERE NOT EXISTS (SELECT 1 FROM user_profile p WHERE p.user_id = u.id);

-- ============================================================================================
-- 3. address -> text on account_details
-- ============================================================================================
ALTER TABLE account_details ADD COLUMN address TEXT;
UPDATE account_details d
SET address = nullif(concat_ws(', ', nullif(trim(a.detail_address), ''), nullif(trim(a.others), '')), '')
FROM address a
WHERE a.id = d.address_id;

ALTER TABLE account_details DROP COLUMN address_id;
DROP TABLE address;      -- children before parents
DROP TABLE upazila;
DROP TABLE district;
DROP TABLE division;

-- ============================================================================================
-- 4. roles and permissions per account
--    permission.account_id NULL = template, copied into every new account at signup.
--    role.is_default            = the account's Super Admin / Admin roles: all its permissions, never deleted.
-- ============================================================================================
ALTER TABLE role ADD COLUMN account_id VARCHAR(255);
ALTER TABLE role ADD COLUMN is_default BOOLEAN NOT NULL DEFAULT false;
ALTER TABLE permission ADD COLUMN account_id VARCHAR(255);

-- 4.1 Every account gets its own copy of every existing (shared) permission; those become templates.
CREATE TEMP TABLE perm_map ON COMMIT DROP AS
SELECT a.account_id, p.id AS template_id
FROM account_details a CROSS JOIN permission p
WHERE p.account_id IS NULL;
ALTER TABLE perm_map ADD COLUMN new_id BIGINT;
UPDATE perm_map SET new_id = nextval('permission_seq');

INSERT INTO permission (id, uuid, created_at, updated_at, name, value, description, url, is_deleted, account_id)
SELECT m.new_id, replace(gen_random_uuid()::text, '-', ''),
       (extract(epoch FROM now()) * 1000)::BIGINT, (extract(epoch FROM now()) * 1000)::BIGINT,
       p.name, p.value, p.description, p.url, false, m.account_id
FROM perm_map m JOIN permission p ON p.id = m.template_id;

-- 4.2 Roles per account: the default Super Admin + Admin, plus a copy of every other shared role its
--     users have. Copies become type ROLE_MODERATOR (ROLE_USER / ROLE_GUEST no longer exist) and keep their name.
CREATE TEMP TABLE account_roles ON COMMIT DROP AS
SELECT a.account_id, c.code, c.name, NULL::BIGINT AS template_id, true AS is_default
FROM account_details a
CROSS JOIN (VALUES ('ROLE_SUPER_ADMIN', 'Super Admin'), ('ROLE_ADMIN', 'Admin')) AS c(code, name);

INSERT INTO account_roles (account_id, code, name, template_id, is_default)
SELECT DISTINCT u.account_id, 'ROLE_MODERATOR', coalesce(nullif(trim(r.name), ''), r.code), r.id, false
FROM users u
JOIN user_role ur ON ur.user_id = u.id
JOIN role r ON r.id = ur.role_id AND r.account_id IS NULL
WHERE r.code NOT IN ('ROLE_SUPER_ADMIN', 'ROLE_ADMIN')
  AND u.account_id IN (SELECT account_id FROM account_details);

ALTER TABLE account_roles ADD COLUMN new_id BIGINT;
UPDATE account_roles SET new_id = nextval('role_seq');

INSERT INTO role (id, uuid, created_at, updated_at, name, code, description, welcome_page_url, is_deleted, account_id, is_default)
SELECT ar.new_id, replace(gen_random_uuid()::text, '-', ''),
       (extract(epoch FROM now()) * 1000)::BIGINT, (extract(epoch FROM now()) * 1000)::BIGINT,
       ar.name, ar.code, t.description, t.welcome_page_url, false, ar.account_id, ar.is_default
FROM account_roles ar LEFT JOIN role t ON t.id = ar.template_id;

-- default Super Admin and Admin: every permission of the account
INSERT INTO role_permission (role_id, permission_id)
SELECT ar.new_id, m.new_id
FROM account_roles ar JOIN perm_map m ON m.account_id = ar.account_id
WHERE ar.is_default;

-- copied roles: the account's copies of the permissions the shared role had
INSERT INTO role_permission (role_id, permission_id)
SELECT DISTINCT ar.new_id, m.new_id
FROM account_roles ar
JOIN role_permission rp ON rp.role_id = ar.template_id
JOIN perm_map m ON m.account_id = ar.account_id AND m.template_id = rp.permission_id;

-- 4.3 Move users from the shared roles to their account's roles
--     (shared SUPER_ADMIN / ADMIN -> the default role of that type; any other -> its copy).
INSERT INTO user_role (user_id, role_id)
SELECT DISTINCT ur.user_id, ar.new_id
FROM user_role ur
JOIN role g ON g.id = ur.role_id AND g.account_id IS NULL
JOIN users u ON u.id = ur.user_id
JOIN account_roles ar ON ar.account_id = u.account_id
                     AND (ar.template_id = g.id OR (ar.is_default AND ar.code = g.code));

-- every account needs a Super Admin: promote its oldest user where there is none
INSERT INTO user_role (user_id, role_id)
SELECT oldest.id, ar.new_id
FROM (SELECT DISTINCT ON (account_id) id, account_id FROM users ORDER BY account_id, id) AS oldest
JOIN account_roles ar ON ar.account_id = oldest.account_id AND ar.code = 'ROLE_SUPER_ADMIN'
WHERE NOT EXISTS (SELECT 1 FROM user_role ur WHERE ur.role_id = ar.new_id);

-- 4.4 Delete the old shared roles (links first).
DELETE FROM user_role WHERE role_id IN (SELECT id FROM role WHERE account_id IS NULL);
DELETE FROM role_permission WHERE role_id IN (SELECT id FROM role WHERE account_id IS NULL);
DELETE FROM role WHERE account_id IS NULL;

-- 4.5 Constraints: a role always has an account and a fixed type; names and permission values are unique
--     per account; an account has exactly one Super Admin role.
ALTER TABLE role ALTER COLUMN account_id SET NOT NULL;
ALTER TABLE role ADD CONSTRAINT role_code_check CHECK (code IN ('ROLE_SUPER_ADMIN', 'ROLE_ADMIN', 'ROLE_MODERATOR'));
CREATE UNIQUE INDEX role_account_name_key ON role (account_id, lower(name));
CREATE UNIQUE INDEX role_account_super_admin_key ON role (account_id) WHERE code = 'ROLE_SUPER_ADMIN';
CREATE UNIQUE INDEX permission_account_value_key ON permission (account_id, lower(value)) WHERE account_id IS NOT NULL;

-- 4.6 add_permission(): how a new feature's permission reaches everyone. Safe to call again (idempotent).
--     * template            -> accounts created later get it at signup
--     * copy per account    -> every existing account has it
--     * default roles       -> every account's Super Admin and Admin get it (custom roles do not)
CREATE OR REPLACE FUNCTION add_permission(p_name TEXT, p_value TEXT, p_description TEXT DEFAULT NULL, p_url TEXT DEFAULT NULL)
RETURNS VOID LANGUAGE plpgsql AS $$
DECLARE
    now_ms BIGINT := (extract(epoch FROM now()) * 1000)::BIGINT;
BEGIN
    INSERT INTO permission (id, uuid, created_at, updated_at, name, value, description, url, is_deleted)
    SELECT nextval('permission_seq'), replace(gen_random_uuid()::text, '-', ''), now_ms, now_ms,
           p_name, p_value, p_description, p_url, false
    WHERE NOT EXISTS (SELECT 1 FROM permission WHERE account_id IS NULL AND lower(value) = lower(p_value));

    -- an account that already made a permission with this value keeps its own (it is linked below)
    INSERT INTO permission (id, uuid, created_at, updated_at, name, value, description, url, is_deleted, account_id)
    SELECT nextval('permission_seq'), replace(gen_random_uuid()::text, '-', ''), now_ms, now_ms,
           p_name, p_value, p_description, p_url, false, a.account_id
    FROM account_details a
    WHERE NOT EXISTS (SELECT 1 FROM permission p WHERE p.account_id = a.account_id AND lower(p.value) = lower(p_value));

    INSERT INTO role_permission (role_id, permission_id)
    SELECT r.id, p.id
    FROM role r
    JOIN permission p ON p.account_id = r.account_id AND lower(p.value) = lower(p_value)
    WHERE r.is_default
      AND NOT EXISTS (SELECT 1 FROM role_permission rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);
END $$;

-- 4.7 The permissions the code checks today (AuthorizationConstants).
SELECT add_permission('Read users',              'read-users',              'List the users of the account');
SELECT add_permission('Read user',               'read-user',               'View a user of the account');
SELECT add_permission('Create user',             'create-user',             'Add a user to the account');
SELECT add_permission('Update user',             'update-user',             'Change a user and add roles to them');
SELECT add_permission('Delete user',             'delete-user',             'Remove a user from the account');
SELECT add_permission('Read roles',              'read-roles',              'List and view roles');
SELECT add_permission('Create role',             'create-role',             'Add a role');
SELECT add_permission('Update role',             'update-role',             'Change a role');
SELECT add_permission('Delete role',             'delete-role',             'Remove an unused role');
SELECT add_permission('Assign role permissions', 'assign-role-permissions', 'Give permissions to a role');
SELECT add_permission('Read permissions',        'read-permissions',        'List and view permissions');
SELECT add_permission('Create permission',       'create-permission',       'Add a permission');
SELECT add_permission('Update permission',       'update-permission',       'Change a permission');
SELECT add_permission('Delete permission',       'delete-permission',       'Remove a permission');
SELECT add_permission('Read account',            'read-account',            'View the account details');
SELECT add_permission('Update account',          'update-account',          'Change the account details');

COMMIT;
