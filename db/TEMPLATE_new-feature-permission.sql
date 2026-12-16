-- TEMPLATE: give a new feature's permission to every account's Super Admin and Admin.
-- 1. In code: add the constant to AuthorizationConstants and use it in @PreAuthorize, e.g.
--        String EXPORT_REPORTS = SUPER_ADMIN + "'export-reports'";
--        @PreAuthorize("hasAnyAuthority(" + AuthorizationConstants.EXPORT_REPORTS + ")")
-- 2. Copy this file to db/<yyyy-mm-dd>_<feature>.sql, put one line per permission below, and run it once
--    BEFORE deploying the code:   psql -U postgres -d db-acl -f <yyyy-mm-dd>_<feature>.sql
-- add_permission() (created by 2026-12-16_accounts-profiles-roles.sql) adds the template for future accounts,
-- a copy to every existing account, and links it to each account's default Super Admin and Admin roles.
-- Custom roles do not get it: each account decides that itself. Safe to run twice.
-- Users see the new permission at their next login / token refresh (tokens carry the authorities).

BEGIN;

SELECT add_permission('Export reports', 'export-reports', 'Download reports as CSV');

COMMIT;
