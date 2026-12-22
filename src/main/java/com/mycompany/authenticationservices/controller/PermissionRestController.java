package com.mycompany.authenticationservices.controller;

import com.mycompany.authenticationservices.filter.SearchFilter;
import com.mycompany.authenticationservices.helper.AuthorizationConstants;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import com.mycompany.authenticationservices.dto.PermissionDTO;
import com.mycompany.authenticationservices.dto.Response;
import com.mycompany.authenticationservices.security.AuthenticatedUser;
import com.mycompany.authenticationservices.service.PermissionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@Slf4j
@RestController
@RequestMapping("/api/v1/permissions")
@RequiredArgsConstructor
public class PermissionRestController {
    private final PermissionService permissionService;

    @PreAuthorize("hasAnyAuthority(" + AuthorizationConstants.READ_PERMISSIONS + ")")
    @GetMapping
    public ResponseEntity<?> getPermissions(@AuthenticationPrincipal AuthenticatedUser user, SearchFilter filter) {
        log.info("getting all permission data from DB ");
        return ResponseEntity.ok(new Response("success", "Permission List Retrieved Successfully", permissionService.findAll(user.getAccountId(), filter)));
    }

    @PreAuthorize("hasAnyAuthority(" + AuthorizationConstants.CREATE_PERMISSION + ")")
    @PostMapping
    public ResponseEntity<Response> createPermission(@RequestBody @Valid PermissionDTO permissionDTO, @AuthenticationPrincipal AuthenticatedUser user) {
        PermissionDTO createdPermissionDTO=permissionService.save(user.getAccountId(), permissionDTO);
        return ResponseEntity.created(ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}")
                        .buildAndExpand(createdPermissionDTO.getId()).toUri())
                .body(new Response("success", "Permission Saved Successfully",createdPermissionDTO));
    }

    @PreAuthorize("hasAnyAuthority(" + AuthorizationConstants.READ_PERMISSIONS + ")")
    @GetMapping("/{id}")
    public ResponseEntity<?> getPermissionById(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id) {
        return ResponseEntity.ok(new Response("success", "Permission Loaded Successfully !", permissionService.getPermissionById(user.getAccountId(), id)));
    }

    @PreAuthorize("hasAnyAuthority(" + AuthorizationConstants.UPDATE_PERMISSION + ")")
    @PutMapping
    public ResponseEntity<Response> updatePermission(@RequestBody PermissionDTO permissionDTO, @AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(new Response("success", "Permission Updated Successfully", permissionService.update(user.getAccountId(), permissionDTO)));
    }

    @PreAuthorize("hasAnyAuthority(" + AuthorizationConstants.DELETE_PERMISSION + ")")
    @DeleteMapping("/{id}")
    public ResponseEntity<Response> deletePermission(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable("id") Long id) {
        permissionService.delete(user.getAccountId(), id);
        return ResponseEntity.noContent().build();
    }
}
