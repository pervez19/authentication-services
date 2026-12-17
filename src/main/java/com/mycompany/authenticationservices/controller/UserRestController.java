package com.mycompany.authenticationservices.controller;

import com.mycompany.authenticationservices.dto.Response;
import com.mycompany.authenticationservices.dto.SignupDTO;
import com.mycompany.authenticationservices.dto.UserDTO;
import com.mycompany.authenticationservices.helper.AuthorizationConstants;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import com.mycompany.authenticationservices.entity.UserEntity;
import com.mycompany.authenticationservices.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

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

    @PreAuthorize("hasAnyAuthority(" + AuthorizationConstants.CREATE_USER + ") and #signupDTO.accountId == principal.accountId")
    @PostMapping
    public ResponseEntity<?> createUser(@Valid @RequestBody SignupDTO signupDTO, @AuthenticationPrincipal UserEntity me) {
        log.info("Create user attempt for: " + signupDTO.getEmail());
        UserDTO userDTO = userService.createUser(signupDTO, me);
        return ResponseEntity.created(ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}")
                        .buildAndExpand(userDTO.getId()).toUri())
                .body(new Response("success", "User Saved Successfully", userDTO));
    }

    @PreAuthorize("(hasAnyAuthority(" + AuthorizationConstants.UPDATE_USER + ") or #id == principal.id) and #userDTO.accountId == principal.accountId")
    @PutMapping("/{id}")
    public ResponseEntity<?> updateUser(@RequestBody UserDTO userDTO, @PathVariable Long id, @AuthenticationPrincipal UserEntity me) {
        return ResponseEntity.ok(new Response("success", "User Updated Successful", userService.updateUser(userDTO, id, me)));
    }

    @PreAuthorize("hasAnyAuthority(" + AuthorizationConstants.UPDATE_USER + ") and #userDTO.accountId == principal.accountId")
    @PatchMapping("/{id}")
    public ResponseEntity<?> patchUser(@RequestBody UserDTO userDTO, @PathVariable Long id, @AuthenticationPrincipal UserEntity me) {
        return ResponseEntity.ok(new Response("success", "User Updated Successful", userService.patchUser(userDTO, id, me)));
    }

    @PreAuthorize("hasAnyAuthority(" + AuthorizationConstants.DELETE_USER + ")")
    @DeleteMapping("/account/{accountId}/{id}")
    public ResponseEntity<?> deleteUser(@PathVariable String accountId, @PathVariable Long id, @AuthenticationPrincipal UserEntity me) {
        userService.deleteById(accountId, id, me);
        return ResponseEntity.noContent().build();
    }

    @PreAuthorize("hasAnyAuthority(" + AuthorizationConstants.READ_USER + ") or #id == principal.id")
    @GetMapping("/account/{accountId}/{id}")
    public ResponseEntity<?> getUser(@PathVariable String accountId, @PathVariable("id") Long id) {
        return ResponseEntity.ok(new Response("success", "User Found", userService.getById(accountId, id)));
    }

    @PreAuthorize("hasAnyAuthority(" + AuthorizationConstants.READ_USERS + ")")
    @GetMapping("/account/{accountId}")
    public ResponseEntity<?> getUsersByAccountId(@PathVariable("accountId") String accountId) {
        return ResponseEntity.ok(new Response("success", "User Found", userService.getByAccountId(accountId)));
    }

    @PreAuthorize("hasAnyAuthority(" + AuthorizationConstants.READ_USERS + ")")
    @GetMapping("/account/{accountId}/page")
    public ResponseEntity<?> getUsers(@PathVariable String accountId, Pageable pageable) {
        return ResponseEntity.ok(new Response("success", "User Found", userService.getUsers(accountId, pageable)));
    }
}
