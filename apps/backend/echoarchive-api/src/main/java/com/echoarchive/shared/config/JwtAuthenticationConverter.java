package com.echoarchive.shared.config;

import org.springframework.core.convert.converter.Converter;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimNames;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Converter to transform JWT claims into Spring Security authentication token
 */
public class JwtAuthenticationConverter implements Converter<Jwt, JwtAuthenticationToken> {

    @Override
    public JwtAuthenticationToken convert(Jwt jwt) {
        // Extract claims
        String subject = jwt.getClaimAsString(JwtClaimNames.SUB);
        String email = jwt.getClaimAsString("email");
        String displayName = jwt.getClaimAsString("preferred_username");
        
        // Extract scopes/roles
        List<String> scopes = jwt.getClaimAsStringList("scope");
        Map<String, Object> realmAccess = jwt.getClaim("realm_access");
        List<String> realmAccessRoles = realmAccess != null && realmAccess.get("roles") instanceof List<?> roles
            ? roles.stream().map(Object::toString).collect(Collectors.toList())
            : Collections.emptyList();
        
        // Combine all roles
        Set<String> allRoles = new HashSet<>();
        if (scopes != null) {
            allRoles.addAll(scopes.stream()
                .map(scope -> "SCOPE_" + scope)
                .collect(Collectors.toSet()));
        }
        allRoles.addAll(realmAccessRoles);
        
        // Create authorities
        Collection<SimpleGrantedAuthority> authorities = allRoles.stream()
            .map(SimpleGrantedAuthority::new)
            .collect(Collectors.toSet());
        
        // Create authentication token
        return new JwtAuthenticationToken(
            jwt,
            authorities,
            jwt.getClaimAsString(JwtClaimNames.SUB)
        );
    }

    private Map<String, Object> createPrincipalDetails(Jwt jwt) {
        Map<String, Object> details = new HashMap<>();
        details.put(JwtClaimNames.SUB, jwt.getClaimAsString(JwtClaimNames.SUB));
        details.put("email", jwt.getClaimAsString("email"));
        details.put("preferred_username", jwt.getClaimAsString("preferred_username"));
        details.put("given_name", jwt.getClaimAsString("given_name"));
        details.put("family_name", jwt.getClaimAsString("family_name"));
        return details;
    }
}