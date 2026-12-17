package com.mycompany.authenticationservices.security;

import com.mycompany.authenticationservices.entity.UserEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;

import java.util.function.Supplier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity // enforces @PreAuthorize on controllers; without it the annotation is silently ignored
@RequiredArgsConstructor
public class SecurityConfiguration {

	private final JwtAuthenticationFilter jwtAuthenticationFilter;

	private final AuthenticationProvider authenticationProvider;
	@Bean
	public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception{
		http
			.csrf()
			.disable()
			.authenticationProvider(authenticationProvider)
			.addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
			.exceptionHandling()
			.authenticationEntryPoint(new HandlerAuthenticationEntryPoint())
			.accessDeniedHandler(new HandlerAccessDeniedHandler())
			.and()
			.sessionManagement()
			.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
			.and()
			.authorizeHttpRequests()
			.requestMatchers(AUTH_WHITELIST).permitAll()
			// Tenant boundary: the {accountId} in the URL must be the account of the token's user.
			.requestMatchers("/api/v1/*/account/{accountId}/**").access(SecurityConfiguration::isTokenAccount)
			.anyRequest()
			.authenticated();

		return http.build();
	}


	static AuthorizationDecision isTokenAccount(Supplier<Authentication> authentication, RequestAuthorizationContext context) {
		return new AuthorizationDecision(authentication.get().getPrincipal() instanceof UserEntity user
				&& user.getAccountId().equals(context.getVariables().get("accountId")));
	}

	private static final String[] AUTH_WHITELIST = {
		"/api/v1/auth/signin",
		"/api/v1/auth/signup",
		"/api/v1/auth/refresh-token",
		"/v3/api-docs/**",
		"/v3/api-docs.yaml",
		"/swagger-ui/**",
		"/swagger-ui.html"
	};

}
