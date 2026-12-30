package com.mycompany.authenticationservices.controller;

import com.mycompany.authenticationservices.filter.SearchFilter;
import com.mycompany.authenticationservices.helper.AuthorizationConstants;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import com.mycompany.authenticationservices.security.AuthenticatedUser;
import org.springframework.security.access.prepost.PreAuthorize;
import com.mycompany.authenticationservices.dto.Response;
import com.mycompany.authenticationservices.dto.RoleDTO;
import com.mycompany.authenticationservices.dto.RolePermissionRequestDTO;
import com.mycompany.authenticationservices.service.RoleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.Set;

@Slf4j
@RestController
@RequestMapping("/api/v1/roles")
@RequiredArgsConstructor
public class RoleRestController {

    private final RoleService roleService;

    @PreAuthorize("hasAnyAuthority(" + AuthorizationConstants.READ_ROLES + ")")
    @GetMapping
    public ResponseEntity<?> getRoles(@AuthenticationPrincipal AuthenticatedUser user, SearchFilter filter) {
        log.info("getting all role data from DB ");
        return ResponseEntity.ok(new Response("success", "Role List Retrieved Successfully", roleService.findAll(user.getAccountId(), filter)));
    }

    @PreAuthorize("hasAnyAuthority(" + AuthorizationConstants.CREATE_ROLE + ")")
    @PostMapping
    public ResponseEntity<Response> createRole(@RequestBody @Valid RoleDTO roleDTO, @AuthenticationPrincipal AuthenticatedUser user) {
        RoleDTO createdRoleDTO=roleService.save(user.getAccountId(), roleDTO);
      return ResponseEntity.created(ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}")
                      .buildAndExpand(createdRoleDTO.getId()).toUri())
                .body(new Response("success", "Role Saved Successfully",createdRoleDTO));
    }

    @PreAuthorize("hasAnyAuthority(" + AuthorizationConstants.READ_ROLES + ")")
    @GetMapping("/{id}")
    public ResponseEntity<?> getRoleById(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id) {
        return ResponseEntity.ok(new Response("success", "Role Loaded Successfully !", roleService.findById(user.getAccountId(), id)));
    }

    @PreAuthorize("hasAnyAuthority(" + AuthorizationConstants.UPDATE_ROLE + ")")
    @PutMapping
    public ResponseEntity<Response> updateRole(@RequestBody RoleDTO roleDTO, @AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(new Response("success", "Role Updated Successfully", roleService.update(roleDTO, user)));
    }

    @PreAuthorize("hasAnyAuthority(" + AuthorizationConstants.DELETE_ROLE + ")")
    @DeleteMapping("/{id}")
    public ResponseEntity<Response> deleteRole(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable("id") Long id) {
        roleService.delete(user.getAccountId(), id);
        return ResponseEntity.noContent().build();
    }

    @PreAuthorize("hasAnyAuthority(" + AuthorizationConstants.ASSIGN_ROLE_PERMISSIONS + ")")
    @PostMapping("/role-permission")
    public ResponseEntity<?> updateRolePermission(@RequestBody RolePermissionRequestDTO rolePermissionRequest, @AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(new Response("success", "Role Permission Info saved successfully", roleService.updateRolePermission(rolePermissionRequest, user)));
    }

    /** Body: the ids of all permissions the role must have, e.g. [1, 2]; [] removes them all. */
    @PreAuthorize("hasAnyAuthority(" + AuthorizationConstants.ASSIGN_ROLE_PERMISSIONS + ")")
    @PutMapping("/{id}/permissions")
    public ResponseEntity<?> setRolePermissions(@PathVariable Long id, @RequestBody Set<Long> permissionIds, @AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(new Response("success", "Role Permission Info saved successfully", roleService.setPermissions(id, permissionIds, user)));
    }

    @PreAuthorize("hasAnyAuthority(" + AuthorizationConstants.READ_ROLES + ")")
    @GetMapping("/{id}/permissions")
    public ResponseEntity<?> getRolePermissions(@PathVariable Long id, @AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(new Response("success", "Permission Loaded Successfully !", roleService.getPermissions(user.getAccountId(), id)));
    }

    @PreAuthorize("hasAnyAuthority(" + AuthorizationConstants.READ_ROLES + ")")
    @GetMapping("/permissions")
    public ResponseEntity<?> getPermissionByRoleIds(@AuthenticationPrincipal AuthenticatedUser user, @RequestBody Set<Long> roleIds) {
        return ResponseEntity.ok(new Response("success", "Permission Loaded Successfully !", roleService.getPermissionByRoleIds(user.getAccountId(), roleIds)));
    }

}
