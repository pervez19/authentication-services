package com.mycompany.authenticationservices.security;

import com.mycompany.authenticationservices.entity.UserEntity;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** The {accountId} in the URL must be the account of the token's user. */
class AccountIdMatchTest {

    private final Authentication acc1User = new UsernamePasswordAuthenticationToken(
            new UserEntity().setAccountId("ACC-1"), null, List.of());

    @Test
    void sameAccountIsAllowed() {
        assertThat(SecurityConfiguration.isTokenAccount(() -> acc1User, urlWith("ACC-1")).isGranted()).isTrue();
    }

    @Test
    void otherAccountIsDenied() {
        assertThat(SecurityConfiguration.isTokenAccount(() -> acc1User, urlWith("ACC-2")).isGranted()).isFalse();
    }

    @Test
    void anonymousIsDenied() {
        Authentication anonymous = new AnonymousAuthenticationToken("key", "anonymousUser",
                AuthorityUtils.createAuthorityList("ROLE_ANONYMOUS"));
        assertThat(SecurityConfiguration.isTokenAccount(() -> anonymous, urlWith("ACC-1")).isGranted()).isFalse();
    }

    private static RequestAuthorizationContext urlWith(String accountId) {
        return new RequestAuthorizationContext(new MockHttpServletRequest(), Map.of("accountId", accountId));
    }
}
