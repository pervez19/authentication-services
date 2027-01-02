-- Permissions checked by file-service (its AuthorizationConstants). notification-service needs none:
-- every signed-in user may read their own notifications.
-- Copied from TEMPLATE_new-feature-permission.sql. Run once on db-acl BEFORE deploying file-service:
--   psql -U postgres -d db-acl -v ON_ERROR_STOP=1 -f 2027-01-02_file-permissions.sql
-- The shared Super Admin and Admin roles get them; custom roles are given them by each account.
-- Users see them at their next login / token refresh. Safe to run twice.

BEGIN;

SELECT add_permission('Read files',                'read-files',                'List, view and download files');
SELECT add_permission('Upload file',               'upload-file',               'Upload a file and choose which services may read it');
SELECT add_permission('Delete file',               'delete-file',               'Delete a file');
SELECT add_permission('Purge file',                'purge-file',                'Delete a file permanently, without retention time');
SELECT add_permission('Read storage usage',        'read-storage-usage',        'See how much storage the account uses');

COMMIT;
