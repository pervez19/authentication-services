package com.mycompany.authenticationservices.security;

import com.mycompany.authenticationservices.controller.PermissionRestController;
import com.mycompany.authenticationservices.dto.PermissionDTO;
import com.mycompany.authenticationservices.entity.UserEntity;
import com.mycompany.authenticationservices.service.PermissionService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

/** When the account id comes in the request body, @PreAuthorize must match it to the token's account. */
class BodyAccountIdMatchTest {

    @Configuration
    @EnableMethodSecurity
    static class Config {
        @Bean PermissionService permissionService() { return mock(PermissionService.class); }
        @Bean PermissionRestController permissionController(PermissionService service) { return new PermissionRestController(service); }
    }

    private AnnotationConfigApplicationContext context;
    private PermissionRestController controller;

    @BeforeEach
    void signInToAcc1() {
        context = new AnnotationConfigApplicationContext(Config.class);
        controller = context.getBean(PermissionRestController.class);
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                new UserEntity().setAccountId("ACC-1"), null, AuthorityUtils.createAuthorityList("update-permission")));
    }

    @AfterEach
    void close() {
        SecurityContextHolder.clearContext();
        context.close();
    }

    @Test
    void ownAccountInBodyIsAllowed() {
        assertThatCode(() -> controller.updatePermission(new PermissionDTO().setAccountId("ACC-1"))).doesNotThrowAnyException();
    }

    @Test
    void otherOrMissingAccountInBodyIsDenied() {
        assertThatThrownBy(() -> controller.updatePermission(new PermissionDTO().setAccountId("ACC-2"))).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> controller.updatePermission(new PermissionDTO())).isInstanceOf(AccessDeniedException.class);
    }
}
