package com.mycompany.authenticationservices.service;



import com.mycompany.authenticationservices.dto.PermissionDTO;
import com.mycompany.authenticationservices.entity.PermissionEntity;

import java.util.List;
import java.util.Set;

/** Permissions of the signed-in user's account. */
public interface PermissionService {
    PermissionEntity getPermissionById(Long id);

    PermissionDTO save(PermissionDTO permissionDTO);

    List<PermissionDTO> getPermissions();

    PermissionDTO update(PermissionDTO permissionDTO);

    void delete(Long id);

    /** Gives a new account its own copy of every template permission. */
    Set<PermissionEntity> createDefaultPermissions(String accountId);
}
