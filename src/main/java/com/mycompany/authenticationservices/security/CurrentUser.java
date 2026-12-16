package com.mycompany.authenticationservices.security;

import com.mycompany.authenticationservices.entity.UserEntity;
import com.mycompany.authenticationservices.enums.RoleEnum;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * The signed-in user, as loaded from the database by {@link JwtAuthenticationFilter} on every request.
 * Its account is the tenant boundary: services read and change data of this account only.
 */
public final class CurrentUser {

    private CurrentUser() {
    }

    public static UserEntity get() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof UserEntity user) {
            return user;
        }
        throw new AccessDeniedException("No signed-in user");
    }

    public static String accountId() {
        return get().getAccountId();
    }

    public static boolean isSuperAdmin() {
        return isSuperAdmin(get());
    }

    public static boolean isSuperAdmin(UserEntity user) {
        return user.getRoles().stream().anyMatch(role -> role.getCode() == RoleEnum.ROLE_SUPER_ADMIN);
    }
}
