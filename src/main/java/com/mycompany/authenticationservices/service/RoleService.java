package com.mycompany.authenticationservices.service;



import com.mycompany.authenticationservices.dto.PermissionDTO;
import com.mycompany.authenticationservices.dto.RoleDTO;
import com.mycompany.authenticationservices.dto.RolePermissionRequestDTO;
import com.mycompany.authenticationservices.dto.RolePermissionResponseDTO;
import com.mycompany.authenticationservices.entity.RoleEntity;
import com.mycompany.authenticationservices.filter.RoleFilter;
import com.mycompany.authenticationservices.security.AuthenticatedUser;

import java.util.Collection;
import java.util.List;
import java.util.Set;

/** The shared Super Admin and Admin roles, and the custom roles of one account; {@code actor} is the signed-in user making the change. */
public interface RoleService {
    /** Shared roles or this account's, for assigning to a user; fails if any id is another account's. */
    Set<RoleEntity> getForAssignment(String accountId, Collection<Long> roleIds);

    /** The shared Super Admin and Admin roles, for the user who registers an account. */
    Set<RoleEntity> getDefaultRoles();

    RoleDTO save(String accountId, RoleDTO roleDTO);

    RoleDTO update(RoleDTO newroleDTO, AuthenticatedUser actor);

    void delete(String accountId, Long roleId);

    RoleDTO findById(String accountId, Long id);

    /** A PagedResult, or the whole List when isPagedResult=false. */
    Object findAll(String accountId, RoleFilter filter);

    RolePermissionResponseDTO updateRolePermission(RolePermissionRequestDTO rolePermissionRequestDTO, AuthenticatedUser actor);

    /** Makes these the role's only permissions: missing ones are added, all others removed. Not for the shared roles. */
    RolePermissionResponseDTO setPermissions(Long roleId, Set<Long> permissionIds, AuthenticatedUser actor);

    List<PermissionDTO> getPermissions(String accountId, Long roleId);

    List<PermissionDTO> getPermissionByRoleIds(String accountId, Set<Long> roleIds);
}
