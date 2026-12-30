package com.mycompany.authenticationservices.service;



import com.mycompany.authenticationservices.entity.PermissionEntity;
import com.mycompany.authenticationservices.filter.SearchFilter;

import java.util.Set;

/** Shared permissions (all accounts) and an account's own. Read only. */
public interface PermissionService {
    PermissionEntity getPermissionById(String accountId, Long id);

    /** A PagedResult, or the whole List when isPagedResult=false. */
    Object findAll(String accountId, SearchFilter filter);

    /** The permissions every account has; they belong to no account. */
    Set<PermissionEntity> getSharedPermissions();
}
