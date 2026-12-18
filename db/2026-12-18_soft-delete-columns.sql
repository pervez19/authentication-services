-- authentication-services, 2026-12-18 release.
-- permission, role, users and user_profile now extend SoftDeleteModel:
--   is_deleted BOOLEAN NOT NULL DEFAULT false, deleted_by BIGINT (user id), deleted_at BIGINT (epoch ms),
--   version BIGINT NOT NULL (optimistic locking, @Version).
-- account_details is unchanged (audit columns only, no soft delete).
--
-- Run ONCE on database db-acl BEFORE starting the new authentication-services version
-- (the schema is not auto-updated: spring.jpa.hibernate.ddl-auto = none).
--   psql -U postgres -d db-acl -f 2026-12-18_soft-delete-columns.sql
-- One transaction: if any step fails, nothing is changed. Safe to run again (IF NOT EXISTS).

BEGIN;

-- old rows may have is_deleted = NULL (Boolean field without a default): NULL meant "not deleted"
UPDATE permission   SET is_deleted = false WHERE is_deleted IS NULL;
UPDATE role         SET is_deleted = false WHERE is_deleted IS NULL;
UPDATE users        SET is_deleted = false WHERE is_deleted IS NULL;
UPDATE user_profile SET is_deleted = false WHERE is_deleted IS NULL;

-- version DEFAULT 0 fills existing rows, so Hibernate never sees a NULL version on an existing row
ALTER TABLE permission
    ALTER COLUMN is_deleted SET DEFAULT false,
    ALTER COLUMN is_deleted SET NOT NULL,
    ADD COLUMN IF NOT EXISTS deleted_by BIGINT,
    ADD COLUMN IF NOT EXISTS deleted_at BIGINT,
    ADD COLUMN IF NOT EXISTS version    BIGINT NOT NULL DEFAULT 0;

ALTER TABLE role
    ALTER COLUMN is_deleted SET DEFAULT false,
    ALTER COLUMN is_deleted SET NOT NULL,
    ADD COLUMN IF NOT EXISTS deleted_by BIGINT,
    ADD COLUMN IF NOT EXISTS deleted_at BIGINT,
    ADD COLUMN IF NOT EXISTS version    BIGINT NOT NULL DEFAULT 0;

ALTER TABLE users
    ALTER COLUMN is_deleted SET DEFAULT false,
    ALTER COLUMN is_deleted SET NOT NULL,
    ADD COLUMN IF NOT EXISTS deleted_by BIGINT,
    ADD COLUMN IF NOT EXISTS deleted_at BIGINT,
    ADD COLUMN IF NOT EXISTS version    BIGINT NOT NULL DEFAULT 0;

ALTER TABLE user_profile
    ALTER COLUMN is_deleted SET DEFAULT false,
    ALTER COLUMN is_deleted SET NOT NULL,
    ADD COLUMN IF NOT EXISTS deleted_by BIGINT,
    ADD COLUMN IF NOT EXISTS deleted_at BIGINT,
    ADD COLUMN IF NOT EXISTS version    BIGINT NOT NULL DEFAULT 0;

COMMIT;
