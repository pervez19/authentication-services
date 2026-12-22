package com.mycompany.authenticationservices.service;



import com.mycompany.authenticationservices.dto.PermissionDTO;
import com.mycompany.authenticationservices.entity.PermissionEntity;
import com.mycompany.authenticationservices.filter.SearchFilter;

import java.util.Set;

/** Permissions of one account. */
public interface PermissionService {
    PermissionEntity getPermissionById(String accountId, Long id);

    PermissionDTO save(String accountId, PermissionDTO permissionDTO);

    /** A PagedResult, or the whole List when isPagedResult=false. */
    Object findAll(String accountId, SearchFilter filter);

    PermissionDTO update(String accountId, PermissionDTO permissionDTO);

    void delete(String accountId, Long id);

    /** Gives a new account its own copy of every template permission. */
    Set<PermissionEntity> createDefaultPermissions(String accountId);
}
