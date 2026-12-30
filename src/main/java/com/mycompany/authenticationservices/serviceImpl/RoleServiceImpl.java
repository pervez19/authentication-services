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

    // Types an account may give the roles it creates; SUPER_ADMIN belongs only to the account's default role.
    private static final Set<RoleEnum> CREATABLE_TYPES = Set.of(RoleEnum.ROLE_ADMIN, RoleEnum.ROLE_MODERATOR);

    @Override
    public Set<RoleEntity> getForAssignment(String accountId, Collection<Long> roleIds) {
        Set<Long> ids = new HashSet<>(roleIds);
        List<RoleEntity> found = roleRepository.findAllByIdInAndAccountId(ids, accountId);
        if (found.size() != ids.size()) {
            throw new DataNotFoundException("Role not found for some of these ids " + ids);
        }
        return new HashSet<>(found);
    }

    @Override
    public RoleEntity createDefaultRoles(String accountId) {
        Set<PermissionEntity> permissions = permissionService.createDefaultPermissions(accountId);
        RoleEntity superAdmin = roleRepository.save(newRole(accountId, RoleEnum.ROLE_SUPER_ADMIN, "Super Admin", permissions));
        roleRepository.save(newRole(accountId, RoleEnum.ROLE_ADMIN, "Admin", permissions));
        return superAdmin;
    }

    private static RoleEntity newRole(String accountId, RoleEnum code, String name, Set<PermissionEntity> permissions) {
        return new RoleEntity().setAccountId(accountId).setCode(code).setName(name)
                .setPermissions(new HashSet<>(permissions)).setIsDefault(true); // isDeleted defaults to false
    }

    @Override
    public RoleDTO save(String accountId, RoleDTO roleDTO) {
        if (roleDTO.getCode() == null || !CREATABLE_TYPES.contains(roleDTO.getCode())) { // Set.of rejects null lookups
            throw new BadRequestException("Role type (code) must be ROLE_ADMIN or ROLE_MODERATOR");
        }
        String name = StringUtils.trimToNull(roleDTO.getName());
        if (name == null) {
            throw new BadRequestException("Role name is mandatory");
        }
        if (roleRepository.existsByAccountIdAndNameIgnoreCase(accountId, name)) {
            throw new DuplicateException("Role Already exist !!");
        }
        RoleEntity role = RoleMapper.dtoToEntity().map(roleDTO)
                .setId(null) // always insert: an id from the request must never overwrite an existing role
                .setAccountId(accountId)
                .setName(name)
                .setPermissions(new HashSet<>())
                .setIsDefault(false); // only the roles created with the account are default
        role.setIsDeleted(false);
        return RoleMapper.entityToDto().map(roleRepository.save(role));
    }

    @Override
    public RoleDTO update(RoleDTO newroleDTO, AuthenticatedUser actor) {
        String accountId = actor.getAccountId();
        checkUpdatedRoleIsExist(accountId, newroleDTO);
        RoleEntity role = findInAccount(accountId, newroleDTO.getId());
        checkCanChange(role, actor);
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
        RoleEntity role = findInAccount(accountId, roleId);
        if (Boolean.TRUE.equals(role.getIsDefault())) {
            throw new BadRequestException("The Super Admin and Admin roles of an account cannot be deleted");
        }
        if (userRepository.existsByRoles_Id(roleId)) {
            throw new BadRequestException("Role is assigned to users; remove it from them first");
        }
        roleRepository.delete(role);
    }

    @Override
    public RoleDTO findById(String accountId, Long id) {
        return RoleMapper.entityToDto().map(findInAccount(accountId, id));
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
        if (name != null && roleRepository.existsByAccountIdAndNameIgnoreCaseAndIdNot(accountId, name, roleDTO.getId())) {
            throw new DuplicateException("Role Already exist !!");
        }
    }

    @Override
    public RolePermissionResponseDTO updateRolePermission(RolePermissionRequestDTO rolePermissionRequestDTO, AuthenticatedUser actor) {
        String accountId = actor.getAccountId();
        RoleEntity role = findInAccount(accountId, rolePermissionRequestDTO.getRoleId());
        checkCanChange(role, actor);
        role.getPermissions().addAll(findGrantable(role, rolePermissionRequestDTO.getPermissionIds(), actor));
        return RoleMapper.entityToRolePermissionResponse().map(roleRepository.save(role));
    }

    @Override
    @Transactional
    public RolePermissionResponseDTO setPermissions(Long roleId, Set<Long> permissionIds, AuthenticatedUser actor) {
        RoleEntity role = findInAccount(actor.getAccountId(), roleId);
        checkCanChange(role, actor);
        if (Boolean.TRUE.equals(role.getIsDefault())) {
            throw new BadRequestException("The permissions of the Super Admin and Admin roles of an account cannot be changed");
        }
        Set<PermissionEntity> wanted = findGrantable(role, permissionIds, actor);
        role.getPermissions().retainAll(wanted);
        role.getPermissions().addAll(wanted);
        return RoleMapper.entityToRolePermissionResponse().map(roleRepository.save(role));
    }

    @Override
    public List<PermissionDTO> getPermissions(String accountId, Long roleId) {
        return findInAccount(accountId, roleId).getPermissions().stream().map(PermissionMapper.entityToDto()::map).toList();
    }

    /** Permissions of the actor's account; those the role does not have yet must be the actor's own (no privilege escalation). */
    private Set<PermissionEntity> findGrantable(RoleEntity role, Collection<Long> permissionIds, AuthenticatedUser actor) {
        // getPermissionById only finds permissions of this account
        Set<PermissionEntity> permissions = permissionIds.stream().distinct()
                .map(id -> permissionService.getPermissionById(actor.getAccountId(), id)).collect(Collectors.toSet());
        if (permissions.stream().anyMatch(permission -> !role.getPermissions().contains(permission) && !actor.hasPermission(permission.getValue()))) {
            throw new AccessDeniedException("You can only give permissions that you have yourself");
        }
        return permissions;
    }

    @Override
    public List<PermissionDTO> getPermissionByRoleIds(String accountId, Set<Long> roleIds) {
        return roleRepository.findAllByIdInAndAccountId(roleIds, accountId).stream()
                .flatMap(roleEntity -> roleEntity.getPermissions().stream())
                .map(PermissionMapper.entityToDto()::map).collect(Collectors.toList());
    }

    private RoleEntity findInAccount(String accountId, Long id) {
        return roleRepository.findByIdAndAccountId(id, accountId)
                .orElseThrow(() -> new DataNotFoundException("Role not found for this id" + id));
    }

    // An Admin must not be able to change the role that outranks them.
    private static void checkCanChange(RoleEntity role, AuthenticatedUser actor) {
        if (role.getCode() == RoleEnum.ROLE_SUPER_ADMIN && !actor.hasRole(RoleEnum.ROLE_SUPER_ADMIN)) {
            throw new AccessDeniedException("Only a Super Admin can change the Super Admin role");
        }
    }
}
