package com.echoarchive.shared.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2ErrorCodes;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Hardened JWT claim and algorithm validator for EchoArchive API.
 * Verifies issuer, audience, required subject/expiration, not-before, and allowed asymmetric algorithms.
 */
@Component
public class JwtDecoder implements OAuth2TokenValidator<Jwt> {

    private static final String DEFAULT_ISSUER = "http://localhost:8081/realms/echoarchive";
    private static final String DEFAULT_AUDIENCE = "echoarchive-api";
    private static final Set<String> ALLOWED_ALGORITHMS = Set.of("RS256", "RS384", "RS512", "ES256", "ES384", "ES512", "PS256");

    private final String expectedIssuer;
    private final String expectedAudience;

    public JwtDecoder() {
        this.expectedIssuer = DEFAULT_ISSUER;
        this.expectedAudience = DEFAULT_AUDIENCE;
    }

    @Autowired(required = false)
    public JwtDecoder(KeycloakProperties keycloakProperties) {
        this.expectedIssuer = keycloakProperties != null && keycloakProperties.getIssuer() != null && !keycloakProperties.getIssuer().isBlank()
            ? keycloakProperties.getIssuer().trim()
            : DEFAULT_ISSUER;
        this.expectedAudience = keycloakProperties != null && keycloakProperties.getAudience() != null && !keycloakProperties.getAudience().isBlank()
            ? keycloakProperties.getAudience().trim()
            : DEFAULT_AUDIENCE;
    }

    @Override
    public OAuth2TokenValidatorResult validate(Jwt token) {
        if (token == null) {
            return failure("Token is null", "null_token");
        }
        List<OAuth2Error> errors = new ArrayList<>();

        Object algHeader = token.getHeaders() != null ? token.getHeaders().get("alg") : null;
        if (algHeader != null && !ALLOWED_ALGORITHMS.contains(String.valueOf(algHeader).toUpperCase())) {
            errors.add(new OAuth2Error(
                OAuth2ErrorCodes.INVALID_TOKEN,
                "Disallowed or insecure JWT signing algorithm: " + algHeader,
                "algorithm_validation"
            ));
        }

        if (token.getSubject() == null || token.getSubject().isBlank()) {
            errors.add(new OAuth2Error(
                OAuth2ErrorCodes.INVALID_TOKEN,
                "Missing required subject claim",
                "subject_validation"
            ));
        }

        if (token.getIssuer() == null || !token.getIssuer().toString().equals(expectedIssuer)) {
            errors.add(new OAuth2Error(
                OAuth2ErrorCodes.INVALID_TOKEN,
                "Invalid issuer",
                "issuer_validation"
            ));
        }

        if (token.getAudience() == null || !token.getAudience().contains(expectedAudience)) {
            errors.add(new OAuth2Error(
                OAuth2ErrorCodes.INVALID_TOKEN,
                "Invalid audience",
                "audience_validation"
            ));
        }

        if (token.getExpiresAt() == null || Instant.now().isAfter(token.getExpiresAt())) {
            errors.add(new OAuth2Error(
                OAuth2ErrorCodes.INVALID_TOKEN,
                "Missing or expired token expiration claim",
                "expiration_validation"
            ));
        }

        if (token.getNotBefore() != null && Instant.now().isBefore(token.getNotBefore())) {
            errors.add(new OAuth2Error(
                OAuth2ErrorCodes.INVALID_TOKEN,
                "Token not yet valid",
                "not_before_validation"
            ));
        }

        return errors.isEmpty()
            ? OAuth2TokenValidatorResult.success()
            : OAuth2TokenValidatorResult.failure(errors.get(0));
    }

    private OAuth2TokenValidatorResult failure(String description, String uri) {
        return OAuth2TokenValidatorResult.failure(new OAuth2Error(OAuth2ErrorCodes.INVALID_TOKEN, description, uri));
    }
}
