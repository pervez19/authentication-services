package com.mycompany.authenticationservices.controller;

import com.mycompany.authenticationservices.helper.AuthorizationConstants;
import org.springframework.security.access.prepost.PreAuthorize;
import com.mycompany.authenticationservices.dto.PermissionDTO;
import com.mycompany.authenticationservices.dto.Response;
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
    @GetMapping("/account/{accountId}")
    public ResponseEntity<?> getPermissions(@PathVariable String accountId) {
        log.info("getting all permission data from DB ");
        return ResponseEntity.ok(new Response("success", "Permission List Retrieved Successfully", permissionService.getPermissions(accountId)));
    }

    @PreAuthorize("hasAnyAuthority(" + AuthorizationConstants.CREATE_PERMISSION + ") and #permissionDTO.accountId == principal.accountId")
    @PostMapping
    public ResponseEntity<Response> createPermission(@RequestBody @Valid PermissionDTO permissionDTO) {
        PermissionDTO createdPermissionDTO=permissionService.save(permissionDTO);
        return ResponseEntity.created(ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}")
                        .buildAndExpand(createdPermissionDTO.getId()).toUri())
                .body(new Response("success", "Permission Saved Successfully",createdPermissionDTO));
    }

    @PreAuthorize("hasAnyAuthority(" + AuthorizationConstants.READ_PERMISSIONS + ")")
    @GetMapping("/account/{accountId}/{id}")
    public ResponseEntity<?> getPermissionById(@PathVariable String accountId, @PathVariable Long id) {
        return ResponseEntity.ok(new Response("success", "Permission Loaded Successfully !", permissionService.getPermissionById(accountId, id)));
    }

    @PreAuthorize("hasAnyAuthority(" + AuthorizationConstants.UPDATE_PERMISSION + ") and #permissionDTO.accountId == principal.accountId")
    @PutMapping
    public ResponseEntity<Response> updatePermission(@RequestBody PermissionDTO permissionDTO) {
        return ResponseEntity.ok(new Response("success", "Permission Updated Successfully", permissionService.update(permissionDTO)));
    }

    @PreAuthorize("hasAnyAuthority(" + AuthorizationConstants.DELETE_PERMISSION + ")")
    @DeleteMapping("/account/{accountId}/{id}")
    public ResponseEntity<Response> deletePermission(@PathVariable String accountId, @PathVariable("id") Long id) {
        permissionService.delete(accountId, id);
        return ResponseEntity.noContent().build();
    }
}
