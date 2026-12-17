package com.mycompany.authenticationservices.helper;

/**
 * Arguments for {@code @PreAuthorize("hasAnyAuthority(" + X + ")")}.
 * A Super Admin always passes; everyone else needs the permission (the value of a PermissionEntity).
 * These permission values are seeded with add_permission() in db/2026-12-16_accounts-profiles-roles.sql;
 * a new one is added the same way, see db/TEMPLATE_new-feature-permission.sql.
 */
public interface AuthorizationConstants {

    String SUPER_ADMIN = "'ROLE_SUPER_ADMIN', ";

    // UserRestController
    String READ_USERS = SUPER_ADMIN + "'read-users'";
    String READ_USER = SUPER_ADMIN + "'read-user'";
    String CREATE_USER = SUPER_ADMIN + "'create-user'";
    String UPDATE_USER = SUPER_ADMIN + "'update-user'";
    String DELETE_USER = SUPER_ADMIN + "'delete-user'";

    // RoleRestController
    String READ_ROLES = SUPER_ADMIN + "'read-roles'";
    String CREATE_ROLE = SUPER_ADMIN + "'create-role'";
    String UPDATE_ROLE = SUPER_ADMIN + "'update-role'";
    String DELETE_ROLE = SUPER_ADMIN + "'delete-role'";
    String ASSIGN_ROLE_PERMISSIONS = SUPER_ADMIN + "'assign-role-permissions'";

    // PermissionRestController
    String READ_PERMISSIONS = SUPER_ADMIN + "'read-permissions'";
    String CREATE_PERMISSION = SUPER_ADMIN + "'create-permission'";
    String UPDATE_PERMISSION = SUPER_ADMIN + "'update-permission'";
    String DELETE_PERMISSION = SUPER_ADMIN + "'delete-permission'";

    // AccountDetailsRestController
    String READ_ACCOUNT = SUPER_ADMIN + "'read-account'";
    String UPDATE_ACCOUNT = SUPER_ADMIN + "'update-account'";
}
