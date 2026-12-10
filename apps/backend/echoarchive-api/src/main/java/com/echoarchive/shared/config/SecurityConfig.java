package com.echoarchive.shared.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Security configuration for EchoArchive API
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity(securedEnabled = true, jsr250Enabled = true)
public class SecurityConfig {

    private static final String[] PUBLIC_ENDPOINTS = {
        "/actuator/health",
        "/actuator/info",
        "/swagger-ui/**",
        "/v3/api-docs/**",
        "/api/v1/discovery-intelligence/public/**"
    };

    private static final String[] AUTHENTICATED_ENDPOINTS = {
        "/api/v1/auth/**",
        "/api/v1/users/**",
        "/api/v1/organizations/**",
        "/api/v1/invitations/**",
        "/api/v1/search/**",
        "/api/v1/ai/**",
        "/api/v1/admin/ai/**",
        "/api/v1/community/**",
        "/api/v1/admin/community/**",
        "/api/v1/discovery/**",
        "/api/v1/admin/discovery/**",
        "/api/v1/discovery-intelligence/**",
        "/api/v1/interoperability/**",
        "/api/v1/analytics/**",
        "/api/v1/records/**",
        "/api/v1/collections/**",
        "/api/v1/media/**",
        "/api/v1/languages/**"
    };

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .sessionManagement(session -> session
                .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(authz -> authz
                .requestMatchers(PUBLIC_ENDPOINTS).permitAll()
                .requestMatchers(AUTHENTICATED_ENDPOINTS).authenticated()
                .anyRequest().denyAll()
            )
            .oauth2ResourceServer(oauth2 -> oauth2
                .jwt(jwt -> jwt
                    .jwtAuthenticationConverter(new JwtAuthenticationConverter())
                )
            );

        return http.build();
    }
}