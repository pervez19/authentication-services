package com.mycompany.authenticationservices.controller;

import com.mycompany.authenticationservices.dto.LoginResponseDTO;
import com.mycompany.authenticationservices.dto.PermissionDTO;
import com.mycompany.authenticationservices.dto.RoleDTO;
import com.mycompany.authenticationservices.dto.UserDTO;
import com.mycompany.authenticationservices.entity.PermissionEntity;
import com.mycompany.authenticationservices.entity.RoleEntity;
import com.mycompany.authenticationservices.entity.UserEntity;
import com.mycompany.authenticationservices.enums.RoleEnum;
import com.mycompany.authenticationservices.filter.RoleFilter;
import com.mycompany.authenticationservices.filter.SearchFilter;
import com.mycompany.authenticationservices.filter.UserFilter;
import com.mycompany.authenticationservices.security.Config;
import com.mycompany.authenticationservices.security.JwtConfig;
import com.mycompany.authenticationservices.security.JwtTokenService;
import com.mycompany.authenticationservices.security.JwtTokenServiceTest;
import com.mycompany.authenticationservices.security.SecurityConfiguration;
import com.mycompany.authenticationservices.security.TokenRevocationService;
import com.mycompany.authenticationservices.service.AccountDetailsService;
import com.mycompany.authenticationservices.service.AuthenticationService;
import com.mycompany.authenticationservices.service.PasswordResetService;
import com.mycompany.authenticationservices.service.PermissionService;
import com.mycompany.authenticationservices.service.RoleService;
import com.mycompany.authenticationservices.service.UserService;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** The real security chain with real signed tokens: every endpoint works on the account of the signed-in user. */
@WebMvcTest(properties = {"spring.cloud.config.enabled=false", "eureka.client.enabled=false", "applications.jwtConfig.prefix=Bearer",
        "applications.jwtConfig.expirationDateInMs=60000", "applications.jwtConfig.refreshExpirationDateInMs=120000"})
@Import({SecurityConfiguration.class, Config.class, JwtTokenService.class, AccountFromPrincipalTest.Keys.class})
class AccountFromPrincipalTest {

    @TestConfiguration
    static class Keys {
        @Bean
        JwtConfig jwtConfig() {
            return JwtTokenServiceTest.config(JwtTokenServiceTest.rsaKeyPair());
        }
    }

    @Autowired
    private MockMvc mvc;
    @Autowired
    private JwtTokenService jwt;

    @MockBean
    private UserService users; // also the UserDetailsService that loads the principal
    @MockBean
    private RoleService roles;
    @MockBean
    private PermissionService permissions;
    @MockBean
    private AccountDetailsService accounts;
    @MockBean
    private AuthenticationService authentication;
    @MockBean
    private PasswordResetService passwords;
    @MockBean
    private TokenRevocationService revocation;

    @Test
    void everyEndpointUsesTheAccountOfTheSignedInUser() throws Exception {
        UserEntity alice = user(RoleEnum.ROLE_SUPER_ADMIN);

        // an accountId in the query string changes nothing
        call(alice, HttpMethod.GET, "/api/v1/users?accountId=ACC-2", null).andExpect(status().isOk());
        call(alice, HttpMethod.GET, "/api/v1/users/7", null).andExpect(status().isOk());
        call(alice, HttpMethod.DELETE, "/api/v1/users/7", null).andExpect(status().isNoContent());
        verify(users).findAll(eq("ACC-1"), any());
        verify(users).getById("ACC-1", 7L);
        verify(users).deleteById(7L, alice);

        call(alice, HttpMethod.GET, "/api/v1/roles", null).andExpect(status().isOk());
        call(alice, HttpMethod.GET, "/api/v1/roles/7", null).andExpect(status().isOk());
        call(alice, HttpMethod.GET, "/api/v1/roles/permissions", "[7]").andExpect(status().isOk());
        call(alice, HttpMethod.DELETE, "/api/v1/roles/7", null).andExpect(status().isNoContent());
        verify(roles).findAll(eq("ACC-1"), any());
        verify(roles).findById("ACC-1", 7L);
        verify(roles).getPermissionByRoleIds("ACC-1", Set.of(7L));
        verify(roles).delete("ACC-1", 7L);

        call(alice, HttpMethod.GET, "/api/v1/roles/7/permissions", null).andExpect(status().isOk());
        call(alice, HttpMethod.PUT, "/api/v1/roles/7/permissions", "[1,2]").andExpect(status().isOk());
        call(alice, HttpMethod.PUT, "/api/v1/users/7/roles", "[]").andExpect(status().isOk());
        verify(roles).getPermissions("ACC-1", 7L);
        verify(roles).setPermissions(7L, Set.of(1L, 2L), alice);
        verify(users).setRoles(7L, Set.of(), alice);
        call(alice, HttpMethod.PUT, "/api/v1/users/7/deactivate", null).andExpect(status().isOk());
        verify(users).setEnabled(7L, false, alice);
        call(alice, HttpMethod.PUT, "/api/v1/users/7/activate", null).andExpect(status().isOk());
        verify(users).setEnabled(7L, true, alice);

        call(alice, HttpMethod.GET, "/api/v1/permissions", null).andExpect(status().isOk());
        call(alice, HttpMethod.GET, "/api/v1/permissions/7", null).andExpect(status().isOk());
        call(alice, HttpMethod.DELETE, "/api/v1/permissions/7", null).andExpect(status().isNoContent());
        verify(permissions).findAll(eq("ACC-1"), any());
        verify(permissions).getPermissionById("ACC-1", 7L);
        verify(permissions).delete("ACC-1", 7L);

        call(alice, HttpMethod.GET, "/api/v1/account-details", null).andExpect(status().isOk());
        call(alice, HttpMethod.PUT, "/api/v1/account-details", "{}").andExpect(status().isOk());
        verify(accounts).getByAccountId("ACC-1");
        verify(accounts).update(eq("ACC-1"), any());

        call(alice, HttpMethod.POST, "/api/v1/auth/reset-password",
                "{\"currentPassword\":\"old-secret\",\"newPassword\":\"new-secret\"}").andExpect(status().isOk());
        verify(passwords).resetPassword(alice, "old-secret", "new-secret");
    }

    @Test
    void listsReadSearchAndPagingFromTheQueryString() throws Exception {
        String query = "?search=ali&isPagedResult=false&pageNo=2&pageSize=5&sortBy=name&sortDirection=ASC";
        for (String list : new String[]{"users", "roles", "permissions"}) {
            call(user(RoleEnum.ROLE_SUPER_ADMIN), HttpMethod.GET, "/api/v1/" + list + query, null).andExpect(status().isOk());
        }
        verify(users).findAll("ACC-1", expected(new UserFilter()));
        verify(roles).findAll("ACC-1", expected(new RoleFilter()));
        verify(permissions).findAll("ACC-1", expected(new SearchFilter()));
    }

    private static <F extends SearchFilter> F expected(F filter) {
        filter.setSearch("ali");
        filter.setIsPagedResult(false);
        filter.setPageNo(2);
        filter.setPageSize(5);
        filter.setSortBy("name");
        filter.setSortDirection("ASC");
        return filter;
    }

    @Test
    void usersFilterByRoleRolesByDefaultAndBothByCreationTime() throws Exception {
        UserEntity alice = user(RoleEnum.ROLE_SUPER_ADMIN);
        call(alice, HttpMethod.GET, "/api/v1/users?roleId=7&enabled=false&createdAtFrom=1000&createdAtTo=2000", null).andExpect(status().isOk());
        call(alice, HttpMethod.GET, "/api/v1/roles?isDefault=false", null).andExpect(status().isOk());
        verify(users).findAll(eq("ACC-1"), argThat(filter -> filter.roleIdOrAny() == 7 && filter.enabledValues().equals(List.of(false))
                && filter.createdFromOrMin() == 1000 && filter.createdToOrMax() == 2000));
        verify(roles).findAll(eq("ACC-1"), argThat(filter -> filter.defaultValues().equals(List.of(false))
                && filter.createdFromOrMin() == 0 && filter.createdToOrMax() == Long.MAX_VALUE));
    }

    @Test
    void refreshTokenTravelsOnlyInAnHttpOnlyCookie() throws Exception {
        LoginResponseDTO tokens = new LoginResponseDTO().setToken("at").setRefreshToken("rt-2");
        when(authentication.authenticateUser(any())).thenReturn(tokens);
        when(authentication.refreshToken("rt-1")).thenReturn(tokens);
        String cookie = "refresh_token=rt-2; Path=/api/v1/auth; Secure; HttpOnly; SameSite=Strict";

        mvc.perform(post("/api/v1/auth/signin").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"alice@example.com\",\"password\":\"secret123\"}"))
                .andExpect(status().isOk()).andExpect(header().string("Set-Cookie", cookie))
                .andExpect(jsonPath("$.data.token").value("at")).andExpect(jsonPath("$.data.refreshToken").doesNotExist());
        mvc.perform(post("/api/v1/auth/refresh-token").cookie(new Cookie("refresh_token", "rt-1")))
                .andExpect(status().isOk()).andExpect(header().string("Set-Cookie", cookie))
                .andExpect(jsonPath("$.data.refreshToken").doesNotExist());
        mvc.perform(post("/api/v1/auth/refresh-token")).andExpect(status().isUnauthorized());
    }

    @Test
    void logoutWithoutAnAccessTokenRevokesAndDeletesTheCookie() throws Exception {
        mvc.perform(post("/api/v1/auth/logout").cookie(new Cookie("refresh_token", "rt-1")))
                .andExpect(status().isOk()).andExpect(cookie().maxAge("refresh_token", 0));
        verify(authentication).logout(null, "rt-1");
    }

    @Test
    void signupRejectsAShortPassword() throws Exception {
        mvc.perform(post("/api/v1/auth/signup").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Bob\",\"email\":\"bob@example.com\",\"password\":\"short\"}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(authentication);
    }

    @Test
    void accountIdAndUserIdInTheBodyAreIgnored() throws Exception {
        UserEntity alice = user(RoleEnum.ROLE_SUPER_ADMIN);
        String body = "{\"id\":99,\"accountId\":\"ACC-2\",\"name\":\"Bob\",\"email\":\"bob@example.com\",\"password\":\"secret123\"}";
        when(users.createUser(any(), any())).thenReturn(new UserDTO().setId(7L).setAccountId("ACC-1"));
        when(roles.save(any(), any())).thenReturn(new RoleDTO());
        when(permissions.save(any(), any())).thenReturn(new PermissionDTO());

        call(alice, HttpMethod.POST, "/api/v1/users", body).andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.id").value(7)) // still in responses
                .andExpect(jsonPath("$.data.accountId").value("ACC-1"));
        call(alice, HttpMethod.PUT, "/api/v1/users/7", body).andExpect(status().isOk());
        call(alice, HttpMethod.PATCH, "/api/v1/users/7", body).andExpect(status().isOk());
        verify(users).createUser(argThat(dto -> dto.getId() == null && dto.getAccountId() == null), eq(alice));
        verify(users).updateUser(argThat(dto -> dto.getId() == null && dto.getAccountId() == null), eq(7L), eq(alice));
        verify(users).patchUser(argThat(dto -> dto.getId() == null && dto.getAccountId() == null), eq(7L), eq(alice));

        call(alice, HttpMethod.POST, "/api/v1/roles", body).andExpect(status().isCreated());
        call(alice, HttpMethod.PUT, "/api/v1/roles", body).andExpect(status().isOk());
        call(alice, HttpMethod.POST, "/api/v1/roles/role-permission", "{\"accountId\":\"ACC-2\"}").andExpect(status().isOk());
        verify(roles).save(eq("ACC-1"), argThat(dto -> dto.getAccountId() == null));
        verify(roles).update(argThat(dto -> dto.getId() == 99 && dto.getAccountId() == null), eq(alice)); // 99 = the role to change
        verify(roles).updateRolePermission(any(), eq(alice));

        call(alice, HttpMethod.POST, "/api/v1/permissions", body).andExpect(status().isCreated());
        call(alice, HttpMethod.PUT, "/api/v1/permissions", body).andExpect(status().isOk());
        verify(permissions).save(eq("ACC-1"), argThat(dto -> dto.getAccountId() == null));
        verify(permissions).update(eq("ACC-1"), argThat(dto -> dto.getId() == 99 && dto.getAccountId() == null));

        call(alice, HttpMethod.PUT, "/api/v1/account-details", "{\"accountId\":\"ACC-2\"}").andExpect(status().isOk());
        verify(accounts).update(eq("ACC-1"), argThat(dto -> dto.getAccountId() == null));
    }

    @Test
    void writesWithoutPermissionAre403ButUsersMayUpdateThemselves() throws Exception {
        UserEntity bob = user(RoleEnum.ROLE_MODERATOR, "read-roles"); // id 1
        String body = "{\"name\":\"Bob\",\"email\":\"bob@example.com\",\"password\":\"secret123\"}";

        call(bob, HttpMethod.PUT, "/api/v1/users/1", body).andExpect(status().isOk());
        call(bob, HttpMethod.PUT, "/api/v1/users/2", body).andExpect(status().isForbidden());
        call(bob, HttpMethod.PATCH, "/api/v1/users/1", body).andExpect(status().isForbidden());
        call(bob, HttpMethod.POST, "/api/v1/users", body).andExpect(status().isForbidden());
        call(bob, HttpMethod.POST, "/api/v1/roles", body).andExpect(status().isForbidden());
        call(bob, HttpMethod.PUT, "/api/v1/roles", body).andExpect(status().isForbidden());
        call(bob, HttpMethod.POST, "/api/v1/roles/role-permission", body).andExpect(status().isForbidden());
        call(bob, HttpMethod.PUT, "/api/v1/roles/7/permissions", "[1]").andExpect(status().isForbidden());
        call(bob, HttpMethod.PUT, "/api/v1/users/1/roles", "[1]").andExpect(status().isForbidden());
        call(bob, HttpMethod.PUT, "/api/v1/users/2/deactivate", null).andExpect(status().isForbidden());
        call(bob, HttpMethod.PUT, "/api/v1/users/2/activate", null).andExpect(status().isForbidden());
        call(bob, HttpMethod.POST, "/api/v1/permissions", body).andExpect(status().isForbidden());
        call(bob, HttpMethod.PUT, "/api/v1/permissions", body).andExpect(status().isForbidden());
        call(bob, HttpMethod.PUT, "/api/v1/account-details", body).andExpect(status().isForbidden());
        verifyNoInteractions(roles, permissions, accounts);
    }

    @Test
    void missingPermissionIs403ButUsersMayReadThemselves() throws Exception {
        UserEntity bob = user(RoleEnum.ROLE_MODERATOR, "read-roles"); // id 1

        call(bob, HttpMethod.GET, "/api/v1/roles", null).andExpect(status().isOk());
        call(bob, HttpMethod.GET, "/api/v1/users/1", null).andExpect(status().isOk());
        call(bob, HttpMethod.GET, "/api/v1/users/2", null).andExpect(status().isForbidden());
        call(bob, HttpMethod.GET, "/api/v1/users", null).andExpect(status().isForbidden());
        call(bob, HttpMethod.DELETE, "/api/v1/users/1", null).andExpect(status().isForbidden());
        call(bob, HttpMethod.DELETE, "/api/v1/roles/7", null).andExpect(status().isForbidden());
        call(bob, HttpMethod.GET, "/api/v1/permissions", null).andExpect(status().isForbidden());
        call(bob, HttpMethod.GET, "/api/v1/account-details", null).andExpect(status().isForbidden());
        verify(users, never()).deleteById(any(), any());
    }

    @Test
    void noTokenRefreshTokenOrRevokedTokenIs401() throws Exception {
        UserEntity alice = user(RoleEnum.ROLE_SUPER_ADMIN);
        mvc.perform(request(HttpMethod.GET, "/api/v1/users")).andExpect(status().isUnauthorized());
        String refresh = jwt.doGenerateRefreshToken(new UsernamePasswordAuthenticationToken(alice, null));
        mvc.perform(request(HttpMethod.GET, "/api/v1/users").header("Authorization", "Bearer " + refresh))
                .andExpect(status().isUnauthorized());
        when(revocation.isRevoked(any())).thenReturn(true);
        call(alice, HttpMethod.GET, "/api/v1/users", null).andExpect(status().isUnauthorized());
        verify(users, never()).findAll(any(), any());
    }

    private ResultActions call(UserEntity user, HttpMethod method, String url, String body) throws Exception {
        when(users.loadUserByUsername(user.getEmail())).thenReturn(user);
        String token = jwt.doGenerateToken(new UsernamePasswordAuthenticationToken(user, null));
        var request = request(method, url).header("Authorization", "Bearer " + token);
        return mvc.perform(body == null ? request : request.contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private static UserEntity user(RoleEnum code, String... permissionValues) {
        Set<PermissionEntity> granted = Arrays.stream(permissionValues).map(value -> {
            PermissionEntity permission = new PermissionEntity();
            permission.setValue(value);
            return permission;
        }).collect(Collectors.toSet());
        return new UserEntity().setId(1L).setAccountId("ACC-1").setEmail("user@example.com")
                .setRoles(Set.of(new RoleEntity().setCode(code).setPermissions(granted)));
    }
}
