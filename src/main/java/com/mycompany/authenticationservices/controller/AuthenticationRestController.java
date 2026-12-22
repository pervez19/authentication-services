package com.mycompany.authenticationservices.controller;

import com.mycompany.authenticationservices.dto.*;
import com.mycompany.authenticationservices.security.JwtTokenService;
import com.mycompany.authenticationservices.service.AuthenticationService;
import com.mycompany.authenticationservices.service.PasswordResetService;
import com.mycompany.authenticationservices.security.AuthenticatedUser;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import io.jsonwebtoken.UnsupportedJwtException;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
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

    static final String REFRESH_COOKIE = "refresh_token";

    /** Strict / Lax: frontend and API on the same site. None: on different sites (needed for tunnels). */
    @Value("${applications.refreshCookie.sameSite:Strict}")
    private String sameSite;

    @PostMapping("/signin")
    public ResponseEntity<?> authenticateUser(@Valid @RequestBody LoginDTO loginDTO) {
        log.info("Sign in attempt from  user: " + loginDTO.email());
        LoginResponseDTO authenticationResponse = authenticationService.authenticateUser(loginDTO);
        return withRefreshCookie(authenticationResponse.getRefreshToken())
                .body(new Response("success", "Login Successful", authenticationResponse));
    }

    /** Public (the access token may already be expired). The refresh token comes from, and is replaced in, the cookie. */
    @PostMapping("/refresh-token")
    public ResponseEntity<?> refreshToken(@CookieValue(name = REFRESH_COOKIE, required = false) String refreshToken) {
        if (StringUtils.isBlank(refreshToken)) {
            throw new UnsupportedJwtException("Refresh token is missing"); // 401
        }
        LoginResponseDTO tokens = authenticationService.refreshToken(refreshToken);
        return withRefreshCookie(tokens.getRefreshToken())
                .body(new Response("success", "Token Refreshed Successfully", tokens));
    }

    /**
     * Public, so signing out also works when the access token has already expired.
     * Revokes the access token (header) and the refresh token (cookie), and deletes the cookie.
     */
    @PostMapping("/logout")
    public ResponseEntity<?> logout(@RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String authorization,
                                    @CookieValue(name = REFRESH_COOKIE, required = false) String refreshToken) {
        authenticationService.logout(jwtTokenService.resolveToken(authorization).orElse(null), refreshToken);
        return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE, refreshCookie("").maxAge(0).build().toString())
                .body(new Response("success", "Logout Successful", null));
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
                                           @AuthenticationPrincipal AuthenticatedUser user) {
        passwordResetService.resetPassword(user, resetPasswordDTO.currentPassword(), resetPasswordDTO.newPassword());
        return ResponseEntity.ok(new Response("success", "Password has been changed. Please sign in again.", null));
    }

    @PostMapping("/signup")
    public ResponseEntity<?> registration(@Valid @RequestBody SignupDTO signupDTO) {
        log.info("Sign up attempt from  user: " + signupDTO.getEmail());
        UserDTO userDTO = authenticationService.registration(signupDTO);
        return ResponseEntity.ok(new Response("success", "Registration Successfully", userDTO));
    }

    private ResponseEntity.BodyBuilder withRefreshCookie(String refreshToken) {
        return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE, refreshCookie(refreshToken).build().toString());
    }

    // No CSRF token needed, even with SameSite=None: the gateway demands the custom gatewayKey header, which another
    // website can only send after a CORS preflight, and CorsConfig refuses unknown websites.
    // No max-age: the browser drops the cookie when it closes.
    private ResponseCookie.ResponseCookieBuilder refreshCookie(String value) {
        return ResponseCookie.from(REFRESH_COOKIE, value)
                .httpOnly(true).secure(true).sameSite(sameSite).path("/api/v1/auth");
    }
}
