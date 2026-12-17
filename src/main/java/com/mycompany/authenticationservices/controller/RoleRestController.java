package com.mycompany.authenticationservices.controller;

import com.mycompany.authenticationservices.helper.AuthorizationConstants;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import com.mycompany.authenticationservices.entity.UserEntity;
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
    @GetMapping("/account/{accountId}")
    public ResponseEntity<?> getRoles(@PathVariable String accountId) {
        log.info("getting all role data from DB ");
        return ResponseEntity.ok(new Response("success", "Role List Retrieved Successfully", roleService.findAll(accountId)));
    }

    @PreAuthorize("hasAnyAuthority(" + AuthorizationConstants.CREATE_ROLE + ") and #roleDTO.accountId == principal.accountId")
    @PostMapping
    public ResponseEntity<Response> createRole(@RequestBody @Valid RoleDTO roleDTO) {
        RoleDTO createdRoleDTO=roleService.save(roleDTO);
      return ResponseEntity.created(ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}")
                      .buildAndExpand(createdRoleDTO.getId()).toUri())
                .body(new Response("success", "Role Saved Successfully",createdRoleDTO));
    }

    @PreAuthorize("hasAnyAuthority(" + AuthorizationConstants.READ_ROLES + ")")
    @GetMapping("/account/{accountId}/{id}")
    public ResponseEntity<?> getRoleById(@PathVariable String accountId, @PathVariable Long id) {
        return ResponseEntity.ok(new Response("success", "Role Loaded Successfully !", roleService.findById(accountId, id)));
    }

    @PreAuthorize("hasAnyAuthority(" + AuthorizationConstants.UPDATE_ROLE + ") and #roleDTO.accountId == principal.accountId")
    @PutMapping
    public ResponseEntity<Response> updateRole(@RequestBody RoleDTO roleDTO, @AuthenticationPrincipal UserEntity me) {
        return ResponseEntity.ok(new Response("success", "Role Updated Successfully", roleService.update(roleDTO, me)));
    }

    @PreAuthorize("hasAnyAuthority(" + AuthorizationConstants.DELETE_ROLE + ")")
    @DeleteMapping("/account/{accountId}/{id}")
    public ResponseEntity<Response> deleteRole(@PathVariable String accountId, @PathVariable("id") Long id) {
        roleService.delete(accountId, id);
        return ResponseEntity.noContent().build();
    }

    @PreAuthorize("hasAnyAuthority(" + AuthorizationConstants.ASSIGN_ROLE_PERMISSIONS + ") and #rolePermissionRequest.accountId == principal.accountId")
    @PostMapping("/role-permission")
    public ResponseEntity<?> updateRolePermission(@RequestBody RolePermissionRequestDTO rolePermissionRequest, @AuthenticationPrincipal UserEntity me) {
        return ResponseEntity.ok(new Response("success", "Role Permission Info saved successfully", roleService.updateRolePermission(rolePermissionRequest, me)));
    }

    @PreAuthorize("hasAnyAuthority(" + AuthorizationConstants.READ_ROLES + ")")
    @GetMapping("/account/{accountId}/permissions")
    public ResponseEntity<?> getPermissionByRoleIds(@PathVariable String accountId, @RequestBody Set<Long> roleIds) {
        return ResponseEntity.ok(new Response("success", "Permission Loaded Successfully !", roleService.getPermissionByRoleIds(accountId, roleIds)));
    }

}
