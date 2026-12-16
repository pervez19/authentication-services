package com.mycompany.authenticationservices.serviceImpl;


import com.mycompany.authenticationservices.dto.PermissionDTO;
import com.mycompany.authenticationservices.entity.PermissionEntity;
import com.mycompany.authenticationservices.entity.RoleEntity;
import com.mycompany.authenticationservices.exception.DataNotFoundException;
import com.mycompany.authenticationservices.exception.DuplicateException;
import com.mycompany.authenticationservices.mapper.AppMapper;
import com.mycompany.authenticationservices.repository.PermissionRepository;
import com.mycompany.authenticationservices.repository.RoleRepository;
import com.mycompany.authenticationservices.security.CurrentUser;
import com.mycompany.authenticationservices.service.PermissionService;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.ObjectUtils;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PermissionServiceImpl implements PermissionService {

    private final PermissionRepository permissionRepository;

    private final RoleRepository roleRepository;

    @Override
    public PermissionEntity getPermissionById(Long id) {
        return permissionRepository.findByIdAndAccountId(id, CurrentUser.accountId())
                .orElseThrow(() -> new DataNotFoundException("Permission not found for this id" + id));
    }

    @Override
    @Transactional
    public PermissionDTO save(PermissionDTO permissionDTO) {
        String accountId = CurrentUser.accountId();
        if (permissionRepository.existsByAccountIdAndNameIgnoreCase(accountId, permissionDTO.getName())) {
            throw new DuplicateException("Permission Already exist !!");
        }
        if (permissionRepository.existsByAccountIdAndValueIgnoreCase(accountId, permissionDTO.getValue())) {
            throw new DuplicateException("Permission Value Already exist !!");
        }
        PermissionEntity permission = AppMapper.permissionDtoToEntity(permissionDTO);
        permission.setId(null); // always insert: an id from the request must never overwrite an existing row
        permission.setAccountId(accountId);
        permission.setIsDeleted(false);
        PermissionEntity saved = permissionRepository.save(permission);
        // The default Super Admin and Admin roles keep "all permissions of the account".
        List<RoleEntity> defaultRoles = roleRepository.findAllByAccountIdAndIsDefaultTrue(accountId);
        defaultRoles.forEach(role -> role.getPermissions().add(saved));
        roleRepository.saveAll(defaultRoles);
        return AppMapper.permissionEntityToDTO(saved);
    }

    @Override
    public List<PermissionDTO> getPermissions() {
        return permissionRepository.findAllByAccountId(CurrentUser.accountId()).stream().map(AppMapper::permissionEntityToDTO).collect(Collectors.toList());
    }

    private void checkUpdatedPermissionIsExist(String accountId, PermissionDTO permissionDTO) {
        if (permissionRepository.existsByAccountIdAndNameIgnoreCaseAndIdNot(accountId, permissionDTO.getName(), permissionDTO.getId())
                || permissionRepository.existsByAccountIdAndValueIgnoreCaseAndIdNot(accountId, permissionDTO.getValue(), permissionDTO.getId())) {
            throw new DuplicateException("Permission Already exist !!");
        }
    }

    @Override
    public PermissionDTO update(PermissionDTO newpermissionDTO) {
        String accountId = CurrentUser.accountId();
        checkUpdatedPermissionIsExist(accountId, newpermissionDTO);
        return AppMapper.permissionEntityToDTO(permissionRepository.findByIdAndAccountId(newpermissionDTO.getId(), accountId).map(permission -> {
            if (!ObjectUtils.isEmpty(StringUtils.trimToNull(newpermissionDTO.getName()))) {
                permission.setName(newpermissionDTO.getName().trim());
            }
            if (!ObjectUtils.isEmpty(StringUtils.trimToNull(newpermissionDTO.getDescription()))) {
                permission.setDescription(newpermissionDTO.getDescription().trim());
            }
            if (!ObjectUtils.isEmpty(StringUtils.trimToNull(newpermissionDTO.getValue()))) {
                permission.setValue(newpermissionDTO.getValue().trim());
            }
            if (!ObjectUtils.isEmpty(StringUtils.trimToNull(newpermissionDTO.getUrl()))) {
                permission.setUrl(newpermissionDTO.getUrl().trim());
            }
            return permissionRepository.save(permission);
        }).orElseThrow(() -> new DataNotFoundException("Permission not found for this id" + newpermissionDTO.getId())));
    }

    @Override
    @Transactional
    public void delete(Long permissionId) {
        PermissionEntity permission = getPermissionById(permissionId);
        // Unlink from roles first: role_permission references the permission.
        List<RoleEntity> roles = roleRepository.findAllByPermissions_Id(permission.getId());
        roles.forEach(role -> role.getPermissions().remove(permission));
        roleRepository.saveAll(roles);
        permissionRepository.delete(permission);
    }

    @Override
    public Set<PermissionEntity> createDefaultPermissions(String accountId) {
        List<PermissionEntity> copies = permissionRepository.findAllByAccountIdIsNull().stream().map(template -> {
            PermissionEntity copy = new PermissionEntity();
            copy.setAccountId(accountId);
            copy.setName(template.getName());
            copy.setValue(template.getValue());
            copy.setDescription(template.getDescription());
            copy.setUrl(template.getUrl());
            copy.setIsDeleted(false);
            return copy;
        }).toList();
        return new HashSet<>(permissionRepository.saveAll(copies));
    }
}
