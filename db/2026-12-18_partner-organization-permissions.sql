-- Permissions checked by partner-organization-service (its AuthorizationConstants).
-- Copied from TEMPLATE_new-feature-permission.sql. Run once on db-acl BEFORE deploying partner-organization-service:
--   psql -U postgres -d db-acl -f 2026-12-18_partner-organization-permissions.sql
-- Every account's Super Admin and Admin roles get them; custom roles are given them by each account.
-- Users see them at their next login / token refresh. Safe to run twice.

BEGIN;

SELECT add_permission('Read partners',            'read-partners',            'List and view partner organizations');
SELECT add_permission('Create partner',           'create-partner',           'Add a partner organization');
SELECT add_permission('Update partner',           'update-partner',           'Change a partner organization');
SELECT add_permission('Delete partner',           'delete-partner',           'Remove a partner organization');

SELECT add_permission('Read projects',            'read-projects',            'List and view projects');
SELECT add_permission('Create project',           'create-project',           'Add a project');
SELECT add_permission('Update project',           'update-project',           'Change a project');
SELECT add_permission('Delete project',           'delete-project',           'Remove a project');

SELECT add_permission('Read partner projects',    'read-partner-projects',    'See which partners work on which projects');
SELECT add_permission('Assign partner project',   'assign-partner-project',   'Assign a partner to a project');
SELECT add_permission('Update partner project',   'update-partner-project',   'Change a partner-project assignment');
SELECT add_permission('Remove partner project',   'remove-partner-project',   'Remove a partner from a project');

SELECT add_permission('Read partner dashboard',   'read-partner-dashboard',   'View partner and project statistics');
SELECT add_permission('Read audit logs',          'read-audit-logs',          'View the change history of partners and projects');

COMMIT;
