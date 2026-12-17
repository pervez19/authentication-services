package com.mycompany.authenticationservices.security;

import com.mycompany.authenticationservices.entity.UserEntity;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.HandlerMapping;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.Map;

/**
 * Tenant boundary for every endpoint with an {accountId} path variable, whatever the URL shape:
 * it must be the account of the token's user. Endpoints taking the account id in the body check it with @PreAuthorize.
 */
@Configuration
public class AccountIdInterceptor implements HandlerInterceptor, WebMvcConfigurer {

    static final String ACCOUNT_ID = "accountId";

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(this);
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        @SuppressWarnings("unchecked")
        Map<String, String> pathVariables = (Map<String, String>) request.getAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE);
        if (pathVariables == null || !pathVariables.containsKey(ACCOUNT_ID)) {
            return true;
        }
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof UserEntity user
                && user.getAccountId().equals(pathVariables.get(ACCOUNT_ID))) {
            return true;
        }
        throw new AccessDeniedException("Account id does not match the signed-in user");
    }
}
