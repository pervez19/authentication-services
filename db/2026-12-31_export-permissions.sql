-- One export permission per list of the dashboard: it shows or hides the "Export CSV" button of that list.
-- Copied from TEMPLATE_new-feature-permission.sql. Run once on db-acl, AFTER 2026-12-31_shared-roles-and-permissions.sql
-- and BEFORE deploying the dashboard:   psql -U postgres -d db-acl -f 2026-12-31_export-permissions.sql
-- The CSV is made in the browser from rows the user can already read, so no backend endpoint checks these.
-- The shared Super Admin and Admin roles get them; custom roles are given them by each account.
-- Users see them at their next login / token refresh. Safe to run twice.

BEGIN;

SELECT add_permission('Export partners',         'export-partners',         'Download the partner list as CSV');
SELECT add_permission('Export projects',         'export-projects',         'Download the project list as CSV');
SELECT add_permission('Export partner projects', 'export-partner-projects', 'Download partner-project assignments as CSV');
SELECT add_permission('Export audit logs',       'export-audit-logs',       'Download the change history as CSV');
SELECT add_permission('Export users',            'export-users',            'Download the user list as CSV');
SELECT add_permission('Export roles',            'export-roles',            'Download the role list as CSV');
SELECT add_permission('Export permissions',      'export-permissions',      'Download the permission list as CSV');

COMMIT;
