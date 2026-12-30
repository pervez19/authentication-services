package com.mycompany.authenticationservices.serviceImpl;


import com.mycompany.authenticationservices.dto.PagedResult;
import com.mycompany.authenticationservices.dto.PermissionDTO;
import com.mycompany.authenticationservices.dto.RoleDTO;
import com.mycompany.authenticationservices.dto.RolePermissionRequestDTO;
import com.mycompany.authenticationservices.dto.RolePermissionResponseDTO;
import com.mycompany.authenticationservices.entity.PermissionEntity;
import com.mycompany.authenticationservices.entity.RoleEntity;
import com.mycompany.authenticationservices.enums.RoleEnum;
import com.mycompany.authenticationservices.exception.BadRequestException;
import com.mycompany.authenticationservices.exception.DataNotFoundException;
import com.mycompany.authenticationservices.exception.DuplicateException;
import com.mycompany.authenticationservices.filter.RoleFilter;
import com.mycompany.authenticationservices.mapper.*;
import com.mycompany.authenticationservices.repository.RoleRepository;
import com.mycompany.authenticationservices.repository.UserRepository;
import com.mycompany.authenticationservices.security.AuthenticatedUser;
import com.mycompany.authenticationservices.service.PermissionService;
import com.mycompany.authenticationservices.service.RoleService;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.ObjectUtils;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RoleServiceImpl implements RoleService {

    private static final Set<String> SORT_FIELDS = Set.of("name", "code", "createdAt", "updatedAt");

    private final RoleRepository roleRepository;

    private final PermissionService permissionService;

    private final UserRepository userRepository;

    @Override
    public Set<RoleEntity> getForAssignment(String accountId, Collection<Long> roleIds) {
        Set<Long> ids = new HashSet<>(roleIds);
        List<RoleEntity> found = roleRepository.findAllReadableById(ids, accountId);
        if (found.size() != ids.size()) {
            throw new DataNotFoundException("Role not found for some of these ids " + ids);
        }
        return new HashSet<>(found);
    }

    @Override
    public Set<RoleEntity> getDefaultRoles() {
        List<RoleEntity> roles = roleRepository.findAllByAccountIdIsNull();
        if (roles.isEmpty()) { // better no signup than an account nobody can manage
            throw new IllegalStateException("The shared roles are missing: run db/2026-12-31_shared-roles-and-permissions.sql");
        }
        return new HashSet<>(roles);
    }

    @Override
    public RoleDTO save(String accountId, RoleDTO roleDTO) {
        String name = StringUtils.trimToNull(roleDTO.getName());
        if (name == null) {
            throw new BadRequestException("Role name is mandatory");
        }
        if (roleRepository.existsByAccountIdIsNullAndNameIgnoreCase(name) || roleRepository.existsByAccountIdAndNameIgnoreCase(accountId, name)) {
            throw new DuplicateException("Role Already exist !!");
        }
        RoleEntity role = RoleMapper.dtoToEntity().map(roleDTO)
                .setId(null) // always insert: an id from the request must never overwrite an existing role
                .setAccountId(accountId)
                .setName(name)
                .setCode(RoleEnum.ROLE_CUSTOM)
                .setPermissions(new HashSet<>())
                .setIsDefault(false); // only the shared roles are default
        role.setIsDeleted(false);
        return RoleMapper.entityToDto().map(roleRepository.save(role));
    }

    @Override
    public RoleDTO update(RoleDTO newroleDTO, AuthenticatedUser actor) {
        String accountId = actor.getAccountId();
        checkUpdatedRoleIsExist(accountId, newroleDTO);
        RoleEntity role = findChangeable(accountId, newroleDTO.getId());
        if (!ObjectUtils.isEmpty(StringUtils.trimToNull(newroleDTO.getName()))) {
            role.setName(newroleDTO.getName().trim());
        }
        if (!ObjectUtils.isEmpty(StringUtils.trimToNull(newroleDTO.getDescription()))) {
            role.setDescription(newroleDTO.getDescription().trim());
        }
        if (!ObjectUtils.isEmpty(StringUtils.trimToNull(newroleDTO.getWelcomePageURL()))) {
            role.setWelcomePageURL(newroleDTO.getWelcomePageURL().trim());
        }
        return RoleMapper.entityToDto().map(roleRepository.save(role));
    }

    @Override
    public void delete(String accountId, Long roleId) {
        RoleEntity role = findChangeable(accountId, roleId);
        if (userRepository.existsByRoles_Id(roleId)) {
            throw new BadRequestException("Role is assigned to users; remove it from them first");
        }
        roleRepository.delete(role);
    }

    @Override
    public RoleDTO findById(String accountId, Long id) {
        return RoleMapper.entityToDto().map(findReadable(accountId, id));
    }

    @Override
    public Object findAll(String accountId, RoleFilter filter) {
        if (filter.pagedResult()) {
            return PagedResult.of(roleRepository.search(accountId, filter.searchPattern(), filter.defaultValues(), filter.createdFromOrMin(), filter.createdToOrMax(),
                    filter.toPageable(SORT_FIELDS, "createdAt")),
                    RoleMapper.entityToDto());
        }
        return ListResultBuilder.build(roleRepository.search(accountId, filter.searchPattern(), filter.defaultValues(), filter.createdFromOrMin(), filter.createdToOrMax(),
                    filter.toSort(SORT_FIELDS, "createdAt")),
                RoleMapper.entityToDto());
    }

    private void checkUpdatedRoleIsExist(String accountId, RoleDTO roleDTO) {
        String name = StringUtils.trimToNull(roleDTO.getName());
        if (name != null && (roleRepository.existsByAccountIdIsNullAndNameIgnoreCase(name)
                || roleRepository.existsByAccountIdAndNameIgnoreCaseAndIdNot(accountId, name, roleDTO.getId()))) {
            throw new DuplicateException("Role Already exist !!");
        }
    }

    @Override
    public RolePermissionResponseDTO updateRolePermission(RolePermissionRequestDTO rolePermissionRequestDTO, AuthenticatedUser actor) {
        String accountId = actor.getAccountId();
        RoleEntity role = findChangeable(accountId, rolePermissionRequestDTO.getRoleId());
        role.getPermissions().addAll(findGrantable(role, rolePermissionRequestDTO.getPermissionIds(), actor));
        return RoleMapper.entityToRolePermissionResponse().map(roleRepository.save(role));
    }

    @Override
    @Transactional
    public RolePermissionResponseDTO setPermissions(Long roleId, Set<Long> permissionIds, AuthenticatedUser actor) {
        RoleEntity role = findChangeable(actor.getAccountId(), roleId);
        Set<PermissionEntity> wanted = findGrantable(role, permissionIds, actor);
        role.getPermissions().retainAll(wanted);
        role.getPermissions().addAll(wanted);
        return RoleMapper.entityToRolePermissionResponse().map(roleRepository.save(role));
    }

    @Override
    public List<PermissionDTO> getPermissions(String accountId, Long roleId) {
        return findReadable(accountId, roleId).getPermissions().stream().map(PermissionMapper.entityToDto()::map).toList();
    }

    /** Shared permissions or the account's own; those the role does not have yet must be the actor's own (no privilege escalation). */
    private Set<PermissionEntity> findGrantable(RoleEntity role, Collection<Long> permissionIds, AuthenticatedUser actor) {
        // getPermissionById does not find another account's permissions
        Set<PermissionEntity> permissions = permissionIds.stream().distinct()
                .map(id -> permissionService.getPermissionById(actor.getAccountId(), id)).collect(Collectors.toSet());
        if (permissions.stream().anyMatch(permission -> !role.getPermissions().contains(permission) && !actor.hasPermission(permission.getValue()))) {
            throw new AccessDeniedException("You can only give permissions that you have yourself");
        }
        return permissions;
    }

    @Override
    public List<PermissionDTO> getPermissionByRoleIds(String accountId, Set<Long> roleIds) {
        return roleRepository.findAllReadableById(roleIds, accountId).stream()
                .flatMap(roleEntity -> roleEntity.getPermissions().stream())
                .map(PermissionMapper.entityToDto()::map).collect(Collectors.toList());
    }

    private RoleEntity findReadable(String accountId, Long id) {
        return roleRepository.findReadableById(id, accountId)
                .orElseThrow(() -> new DataNotFoundException("Role not found for this id" + id));
    }

    /** For every change: a shared role belongs to all accounts, so no account may change it. */
    private RoleEntity findChangeable(String accountId, Long id) {
        RoleEntity role = findReadable(accountId, id);
        if (role.getAccountId() == null) {
            throw new BadRequestException("The Super Admin and Admin roles are shared by all accounts and cannot be changed");
        }
        return role;
    }
}
