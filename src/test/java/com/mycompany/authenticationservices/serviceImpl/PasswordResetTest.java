package com.mycompany.authenticationservices.serviceImpl;

import com.mycompany.authenticationservices.entity.UserEntity;
import com.mycompany.authenticationservices.exception.BadRequestException;
import com.mycompany.authenticationservices.repository.UserRepository;
import com.mycompany.authenticationservices.security.TokenRevocationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Duration;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** Forgot password: links are single-use, hash-only, never reveal emails. Reset password: needs the current password. */
class PasswordResetTest {

    private final UserRepository users = mock(UserRepository.class);
    private final StringRedisTemplate redis = mock(StringRedisTemplate.class);
    @SuppressWarnings("unchecked")
    private final ValueOperations<String, String> values = mock(ValueOperations.class);
    private final PasswordEncoder encoder = mock(PasswordEncoder.class);
    private final TokenRevocationService revocation = mock(TokenRevocationService.class);
    private final GmailServiceImpl gmail = mock(GmailServiceImpl.class);
    private final PasswordResetServiceImpl service =
            new PasswordResetServiceImpl(users, redis, encoder, revocation, gmail, "http://app/reset?token=");

    private final UserEntity alice = new UserEntity().setId(1L).setAccountId("ACC-1").setEmail("alice@example.com").setPassword("old-hash");

    @BeforeEach
    void setUp() {
        when(redis.opsForValue()).thenReturn(values);
        when(users.findByIdAndAccountId(1L, "ACC-1")).thenReturn(Optional.of(alice));
    }

    @Test
    void unknownEmailSendsNothing() throws Exception {
        when(users.findActiveByEmail("nobody@example.com")).thenReturn(Optional.empty());
        service.forgotPassword(" Nobody@Example.com ");
        verify(gmail, never()).sendMail(any(), any(), any());
        verify(values, never()).set(any(), any(), any(Duration.class));
    }

    @Test
    void knownEmailGetsLinkAndOnlyTheHashIsStored() throws Exception {
        when(users.findActiveByEmail("alice@example.com")).thenReturn(Optional.of(alice));
        when(values.setIfAbsent(eq(PasswordResetServiceImpl.SENT_KEY + "alice@example.com"), any(), any(Duration.class))).thenReturn(true);

        service.forgotPassword("Alice@Example.com");

        ArgumentCaptor<String> body = ArgumentCaptor.forClass(String.class);
        verify(gmail).sendMail(any(), body.capture(), eq("alice@example.com"));
        String token = body.getValue().split("token=")[1].split("\\s")[0];
        verify(values).set(PasswordResetServiceImpl.TOKEN_KEY + PasswordResetServiceImpl.sha256(token),
                "alice@example.com", PasswordResetServiceImpl.TOKEN_TTL);
    }

    @Test
    void secondRequestWithinAMinuteSendsNoMail() throws Exception {
        when(users.findActiveByEmail("alice@example.com")).thenReturn(Optional.of(alice));
        when(values.setIfAbsent(any(), any(), any(Duration.class))).thenReturn(false);
        service.forgotPassword("alice@example.com");
        verify(gmail, never()).sendMail(any(), any(), any());
    }

    @Test
    void validTokenSetsHashedPasswordAndSignsOutEverywhere() {
        when(values.getAndDelete(PasswordResetServiceImpl.TOKEN_KEY + PasswordResetServiceImpl.sha256("tok"))).thenReturn("alice@example.com");
        when(users.findActiveByEmail("alice@example.com")).thenReturn(Optional.of(alice));
        when(encoder.encode("new-secret")).thenReturn("new-hash");

        service.confirmForgotPassword("tok", "new-secret");

        assertThat(alice.getPassword()).isEqualTo("new-hash");
        verify(users).save(alice);
        verify(revocation).revokeAllTokensOf("alice@example.com");
    }

    @Test
    void signedInResetNeedsTheCurrentPassword() {
        when(encoder.matches("wrong", "old-hash")).thenReturn(false);
        assertThatThrownBy(() -> service.resetPassword(alice, "wrong", "new-secret")).isInstanceOf(BadRequestException.class);
        verify(users, never()).save(any());
    }

    @Test
    void signedInResetRejectsTheSamePassword() {
        when(encoder.matches("old-secret", "old-hash")).thenReturn(true);
        assertThatThrownBy(() -> service.resetPassword(alice, "old-secret", "old-secret")).isInstanceOf(BadRequestException.class);
        verify(users, never()).save(any());
    }

    @Test
    void signedInResetChangesPasswordAndSignsOutEverywhere() {
        when(encoder.matches("old-secret", "old-hash")).thenReturn(true);
        when(encoder.matches("new-secret", "old-hash")).thenReturn(false);
        when(encoder.encode("new-secret")).thenReturn("new-hash");

        service.resetPassword(alice, "old-secret", "new-secret");

        assertThat(alice.getPassword()).isEqualTo("new-hash");
        verify(users).save(alice);
        verify(revocation).revokeAllTokensOf("alice@example.com");
    }

    @Test
    void unknownExpiredOrUsedTokenIsRejected() {
        when(values.getAndDelete(any())).thenReturn(null); // never issued, expired, or already used once
        assertThatThrownBy(() -> service.confirmForgotPassword("tok", "new-secret")).isInstanceOf(BadRequestException.class);
        verify(users, never()).save(any());
    }
}
