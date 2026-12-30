package com.mycompany.authenticationservices.controller;

import com.mycompany.authenticationservices.filter.SearchFilter;
import com.mycompany.authenticationservices.helper.AuthorizationConstants;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import com.mycompany.authenticationservices.dto.Response;
import com.mycompany.authenticationservices.security.AuthenticatedUser;
import com.mycompany.authenticationservices.service.PermissionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/** Read only: a permission belongs to a check in the code, so it is added with add_permission() in a db/ script. */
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

    @PreAuthorize("hasAnyAuthority(" + AuthorizationConstants.READ_PERMISSIONS + ")")
    @GetMapping("/{id}")
    public ResponseEntity<?> getPermissionById(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id) {
        return ResponseEntity.ok(new Response("success", "Permission Loaded Successfully !", permissionService.getPermissionById(user.getAccountId(), id)));
    }
}
