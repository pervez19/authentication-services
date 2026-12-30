package com.mycompany.authenticationservices.security;

import com.mycompany.authenticationservices.enums.RoleEnum;
import org.springframework.security.core.userdetails.UserDetails;

/**
 * The signed-in user (security "principal"), loaded from the database on every request by JwtAuthenticationFilter.
 * Implemented by UserEntity. {@link #getAccountId()} is the only source of the account every operation is limited to.
 */
public interface AuthenticatedUser extends UserDetails {
    Long getId();

    String getEmail();

    String getAccountId();

    boolean hasRole(RoleEnum code);

    /** Same rule as {@code @PreAuthorize} (AuthorizationConstants): a Super Admin has every permission. */
    default boolean hasPermission(String value) {
        return hasRole(RoleEnum.ROLE_SUPER_ADMIN)
                || getAuthorities().stream().anyMatch(authority -> authority.getAuthority().equals(value));
    }
}
