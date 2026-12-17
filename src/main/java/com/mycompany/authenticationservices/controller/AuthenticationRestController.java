package com.mycompany.authenticationservices.controller;

import com.mycompany.authenticationservices.dto.*;
import com.mycompany.authenticationservices.security.JwtTokenService;
import com.mycompany.authenticationservices.service.AuthenticationService;
import com.mycompany.authenticationservices.service.PasswordResetService;
import com.mycompany.authenticationservices.entity.UserEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthenticationRestController {
    private final AuthenticationService authenticationService;
    private final JwtTokenService jwtTokenService;
    private final PasswordResetService passwordResetService;

    @PostMapping("/signin")
    public ResponseEntity<?> authenticateUser(@Valid @RequestBody LoginDTO loginDTO) {
        log.info("Sign in attempt from  user: " + loginDTO.email());
        LoginResponseDTO authenticationResponse = authenticationService.authenticateUser(loginDTO);
        return ResponseEntity.ok(new Response("success", "Login Successful", authenticationResponse));
    }

    /** Public (the access token may already be expired). Returns a new access + refresh token pair. */
    @PostMapping("/refresh-token")
    public ResponseEntity<?> refreshToken(@Valid @RequestBody RefreshTokenDTO refreshTokenDTO) {
        LoginResponseDTO tokens = authenticationService.refreshToken(refreshTokenDTO.refreshToken());
        return ResponseEntity.ok(new Response("success", "Token Refreshed Successfully", tokens));
    }

    /**
     * Requires a valid access token. Send the refresh token in the body too, otherwise it can still
     * mint new access tokens until it expires.
     */
    @PostMapping("/logout")
    public ResponseEntity<?> logout(@RequestHeader(HttpHeaders.AUTHORIZATION) String authorization,
                                    @RequestBody(required = false) RefreshTokenDTO refreshTokenDTO) {
        authenticationService.logout(jwtTokenService.resolveToken(authorization).orElseThrow(),
                refreshTokenDTO != null ? refreshTokenDTO.refreshToken() : null);
        return ResponseEntity.ok(new Response("success", "Logout Successful", null));
    }

    /** Public (before login), step 1. Same answer whether or not the email is registered. */
    @PostMapping("/forgot-password")
    public ResponseEntity<?> forgotPassword(@Valid @RequestBody ForgotPasswordDTO forgotPasswordDTO) {
        passwordResetService.forgotPassword(forgotPasswordDTO.email());
        return ResponseEntity.ok(new Response("success", "If this email is registered, a reset link has been sent", null));
    }

    /** Public (before login), step 2. The token comes from the email; all sessions of the user are signed out. */
    @PostMapping("/forgot-password/confirm")
    public ResponseEntity<?> confirmForgotPassword(@Valid @RequestBody ForgotPasswordConfirmDTO confirmDTO) {
        passwordResetService.confirmForgotPassword(confirmDTO.token(), confirmDTO.newPassword());
        return ResponseEntity.ok(new Response("success", "Password has been reset. Please sign in.", null));
    }

    /** Signed in only. Needs the current password; all sessions, this one too, are signed out. */
    @PostMapping("/reset-password")
    public ResponseEntity<?> resetPassword(@Valid @RequestBody ResetPasswordDTO resetPasswordDTO,
                                           @AuthenticationPrincipal UserEntity me) {
        passwordResetService.resetPassword(me, resetPasswordDTO.currentPassword(), resetPasswordDTO.newPassword());
        return ResponseEntity.ok(new Response("success", "Password has been changed. Please sign in again.", null));
    }

    @PostMapping("/signup")
    public ResponseEntity<?> registration(@Valid @RequestBody SignupDTO signupDTO) {
        log.info("Sign up attempt from  user: " + signupDTO.getEmail());
        UserDTO userDTO = authenticationService.registration(signupDTO);
        return ResponseEntity.ok(new Response("success", "Registration Successfully", userDTO));
    }
}
