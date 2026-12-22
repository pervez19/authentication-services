package com.mycompany.authenticationservices.serviceImpl;

import com.mycompany.authenticationservices.entity.UserEntity;
import com.mycompany.authenticationservices.exception.BadRequestException;
import com.mycompany.authenticationservices.exception.DataNotFoundException;
import com.mycompany.authenticationservices.repository.UserRepository;
import com.mycompany.authenticationservices.security.AuthenticatedUser;
import com.mycompany.authenticationservices.security.TokenRevocationService;
import com.mycompany.authenticationservices.service.PasswordResetService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Optional;

/**
 * Reset tokens live in Redis only as a SHA-256 hash ({@code pwd-reset:<hash>} = email), so a Redis dump
 * cannot be used to reset passwords. Each token works once and expires after {@link #TOKEN_TTL}.
 */
@Slf4j
@Service
public class PasswordResetServiceImpl implements PasswordResetService {
    static final String TOKEN_KEY = "pwd-reset:";
    static final String SENT_KEY = "pwd-reset-sent:";
    static final Duration TOKEN_TTL = Duration.ofMinutes(15);
    static final Duration RESEND_INTERVAL = Duration.ofMinutes(1);
    static final String INVALID = "Reset link is invalid or has expired";

    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final StringRedisTemplate redis;
    private final PasswordEncoder passwordEncoder;
    private final TokenRevocationService tokenRevocationService;
    private final GmailServiceImpl gmail;
    private final String resetUrl;

    public PasswordResetServiceImpl(UserRepository userRepository, StringRedisTemplate redis, PasswordEncoder passwordEncoder,
                                    TokenRevocationService tokenRevocationService, GmailServiceImpl gmail,
                                    @Value("${applications.passwordReset.url:http://localhost:3000/reset-password?token=}") String resetUrl) {
        this.userRepository = userRepository;
        this.redis = redis;
        this.passwordEncoder = passwordEncoder;
        this.tokenRevocationService = tokenRevocationService;
        this.gmail = gmail;
        this.resetUrl = resetUrl;
    }

    @Override
    public void forgotPassword(String email) {
        String normalized = StringUtils.trimToEmpty(email).toLowerCase(Locale.ROOT);
        Optional<UserEntity> user = userRepository.findActiveByEmail(normalized);
        if (user.isEmpty()) {
            return; // same answer as for a real user: nobody can probe which emails are registered
        }
        // At most one email per address per minute: stops mail bombing a victim.
        if (!Boolean.TRUE.equals(redis.opsForValue().setIfAbsent(SENT_KEY + normalized, "1", RESEND_INTERVAL))) {
            return;
        }
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        redis.opsForValue().set(TOKEN_KEY + sha256(token), normalized, TOKEN_TTL);
        try {
            gmail.sendMail("Reset your password",
                    "Open this link to choose a new password (valid for " + TOKEN_TTL.toMinutes() + " minutes):\n"
                            + resetUrl + token + "\n\nIf you did not ask for this, ignore this email.",
                    normalized);
        } catch (Exception ex) {
            log.error("Password reset email could not be sent: {}", ex.getMessage());
        }
    }

    @Override
    public void confirmForgotPassword(String token, String newPassword) {
        String email = redis.opsForValue().getAndDelete(TOKEN_KEY + sha256(token)); // atomic: a token works once
        if (email == null) {
            throw new BadRequestException(INVALID);
        }
        UserEntity user = userRepository.findActiveByEmail(email).orElseThrow(() -> new BadRequestException(INVALID));
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
        tokenRevocationService.revokeAllTokensOf(email); // whoever knew the old password is signed out too
    }

    @Override
    public void resetPassword(AuthenticatedUser principal, String currentPassword, String newPassword) {
        UserEntity user = userRepository.findByIdAndAccountId(principal.getId(), principal.getAccountId())
                .orElseThrow(() -> new DataNotFoundException("User not found"));
        // A stolen access token alone must not be enough to take over the account.
        if (!passwordEncoder.matches(currentPassword, user.getPassword())) {
            throw new BadRequestException("Current password is wrong");
        }
        if (passwordEncoder.matches(newPassword, user.getPassword())) {
            throw new BadRequestException("New password must be different from the current one");
        }
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
        tokenRevocationService.revokeAllTokensOf(user.getEmail()); // every device, this one too, must sign in again
    }

    static String sha256(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e); // every JVM ships SHA-256
        }
    }
}
