package com.mycompany.authenticationservices.security;

import com.mycompany.authenticationservices.entity.UserEntity;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.servlet.HandlerMapping;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Any {accountId} path variable, whatever the URL shape, must be the account of the token's user. */
class AccountIdMatchTest {

    private final AccountIdInterceptor interceptor = new AccountIdInterceptor();

    @AfterEach
    void signOut() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void sameAccountIsAllowed() {
        signInTo("ACC-1");
        assertThat(interceptor.preHandle(requestWith(Map.of("accountId", "ACC-1")), new MockHttpServletResponse(), null)).isTrue();
    }

    @Test
    void otherAccountIsDenied() {
        signInTo("ACC-1");
        assertThatThrownBy(() -> interceptor.preHandle(requestWith(Map.of("accountId", "ACC-2")), new MockHttpServletResponse(), null))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void notSignedInIsDenied() {
        assertThatThrownBy(() -> interceptor.preHandle(requestWith(Map.of("accountId", "ACC-1")), new MockHttpServletResponse(), null))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void endpointWithoutAccountIdIsNotChecked() {
        assertThat(interceptor.preHandle(requestWith(Map.of("id", "5")), new MockHttpServletResponse(), null)).isTrue();
        assertThat(interceptor.preHandle(new MockHttpServletRequest(), new MockHttpServletResponse(), null)).isTrue();
    }

    private static void signInTo(String accountId) {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                new UserEntity().setAccountId(accountId), null, List.of()));
    }

    private static MockHttpServletRequest requestWith(Map<String, String> pathVariables) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE, pathVariables);
        return request;
    }
}
