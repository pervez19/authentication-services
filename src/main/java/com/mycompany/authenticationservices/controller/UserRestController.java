package com.mycompany.authenticationservices.controller;

import com.mycompany.authenticationservices.dto.Response;
import com.mycompany.authenticationservices.dto.SignupDTO;
import com.mycompany.authenticationservices.dto.UserDTO;
import com.mycompany.authenticationservices.dto.UserProfileDTO;
import com.mycompany.authenticationservices.filter.UserFilter;
import com.mycompany.authenticationservices.helper.AuthorizationConstants;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import com.mycompany.authenticationservices.security.AuthenticatedUser;
import com.mycompany.authenticationservices.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.Set;

@Slf4j
@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserRestController {

    private final UserService userService;

    @RequestMapping("/api-check")
    public @ResponseBody String greeting() {
        return "Hello, World";
    }

    @PreAuthorize("hasAnyAuthority(" + AuthorizationConstants.CREATE_USER + ")")
    @PostMapping
    public ResponseEntity<?> createUser(@Valid @RequestBody SignupDTO signupDTO, @AuthenticationPrincipal AuthenticatedUser user) {
        log.info("Create user attempt for: " + signupDTO.getEmail());
        UserDTO userDTO = userService.createUser(signupDTO, user);
        return ResponseEntity.created(ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}")
                        .buildAndExpand(userDTO.getId()).toUri())
                .body(new Response("success", "User Saved Successfully", userDTO));
    }

    @PreAuthorize("hasAnyAuthority(" + AuthorizationConstants.UPDATE_USER + ") or #id == principal.id")
    @PutMapping("/{id}")
    public ResponseEntity<?> updateUser(@RequestBody UserDTO userDTO, @PathVariable Long id, @AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(new Response("success", "User Updated Successful", userService.updateUser(userDTO, id, user)));
    }

    @PreAuthorize("hasAnyAuthority(" + AuthorizationConstants.UPDATE_USER + ")")
    @PatchMapping("/{id}")
    public ResponseEntity<?> patchUser(@RequestBody UserDTO userDTO, @PathVariable Long id, @AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(new Response("success", "User Updated Successful", userService.patchUser(userDTO, id, user)));
    }

    @PreAuthorize("hasAnyAuthority(" + AuthorizationConstants.UPDATE_USER + ")")
    @PutMapping("/{id}/activate")
    public ResponseEntity<?> activateUser(@PathVariable Long id, @AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(new Response("success", "User Activated Successfully", userService.setEnabled(id, true, user)));
    }

    @PreAuthorize("hasAnyAuthority(" + AuthorizationConstants.UPDATE_USER + ")")
    @PutMapping("/{id}/deactivate")
    public ResponseEntity<?> deactivateUser(@PathVariable Long id, @AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(new Response("success", "User Deactivated Successfully", userService.setEnabled(id, false, user)));
    }

    /** Body: the ids of all roles the user must have, e.g. [1, 2]; [] removes them all. */
    @PreAuthorize("hasAnyAuthority(" + AuthorizationConstants.UPDATE_USER + ")")
    @PutMapping("/{id}/roles")
    public ResponseEntity<?> setUserRoles(@RequestBody Set<Long> roleIds, @PathVariable Long id, @AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(new Response("success", "User Roles Updated Successfully", userService.setRoles(id, roleIds, user)));
    }

    @PreAuthorize("hasAnyAuthority(" + AuthorizationConstants.DELETE_USER + ")")
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteUser(@PathVariable Long id, @AuthenticationPrincipal AuthenticatedUser user) {
        userService.deleteById(id, user);
        return ResponseEntity.noContent().build();
    }

    @PreAuthorize("hasAnyAuthority(" + AuthorizationConstants.READ_USER + ") or #id == principal.id")
    @GetMapping("/{id}")
    public ResponseEntity<?> getUser(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable("id") Long id) {
        return ResponseEntity.ok(new Response("success", "User Found", userService.getById(user.getAccountId(), id)));
    }

    /** Every signed-in user can read and change their own profile; no permission needed. */
    @GetMapping("/me/profile")
    public ResponseEntity<?> getProfile(@AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(new Response("success", "Profile Found", userService.getProfile(user)));
    }

    @PutMapping("/me/profile")
    public ResponseEntity<?> updateProfile(@Valid @RequestBody UserProfileDTO profile, @AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(new Response("success", "Profile Updated Successfully", userService.updateProfile(profile, user)));
    }

    @PreAuthorize("hasAnyAuthority(" + AuthorizationConstants.READ_USERS + ")")
    @GetMapping
    public ResponseEntity<?> getUsers(@AuthenticationPrincipal AuthenticatedUser user, UserFilter filter) {
        return ResponseEntity.ok(new Response("success", "User Found", userService.findAll(user.getAccountId(), filter)));
    }
}
