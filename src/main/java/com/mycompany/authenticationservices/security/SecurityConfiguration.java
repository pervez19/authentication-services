package com.mycompany.authenticationservices.security;

import lombok.RequiredArgsConstructor;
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
			.anyRequest()
			.authenticated();

		return http.build();
	}


	private static final String[] AUTH_WHITELIST = {
		"/api/v1/auth/signin",
		"/api/v1/auth/signup",
		"/api/v1/auth/refresh-token",
		"/api/v1/auth/logout", // must also work when the access token has already expired
		"/api/v1/auth/forgot-password",
		"/api/v1/auth/forgot-password/confirm",
		"/v3/api-docs/**",
		"/v3/api-docs.yaml",
		"/swagger-ui/**",
		"/swagger-ui.html"
	};

}
