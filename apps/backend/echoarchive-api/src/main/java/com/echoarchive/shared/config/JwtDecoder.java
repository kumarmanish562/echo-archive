package com.echoarchive.shared.config;

import com.nimbusds.jwt.JWT;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.nimbusds.jwt.util.DateUtils;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2ErrorCodes;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Component;

import java.net.URL;
import java.text.ParseException;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * JWT decoder and validator for EchoArchive API
 */
@Component
public class JwtDecoder implements OAuth2TokenValidator<Jwt> {

    private static final String ISSUER = "http://localhost:8081/realms/echoarchive";
    private static final String AUDIENCE = "echoarchive-api";

    private final JwtDecoderDelegate delegate;

    public JwtDecoder() {
        this.delegate = new JwtDecoderDelegate();
    }

    @Override
    public OAuth2TokenValidatorResult validate(Jwt token) {
        List<OAuth2Error> errors = new java.util.ArrayList<>();

        // Validate issuer
        if (token.getIssuer() == null || !token.getIssuer().equals(ISSUER)) {
            errors.add(new OAuth2Error(
                OAuth2ErrorCodes.INVALID_TOKEN,
                "Invalid issuer",
                "issuer_validation"
            ));
        }

        // Validate audience
        if (token.getAudience() == null || !token.getAudience().contains(AUDIENCE)) {
            errors.add(new OAuth2Error(
                OAuth2ErrorCodes.INVALID_TOKEN,
                "Invalid audience",
                "audience_validation"
            ));
        }

        // Validate expiration
        if (token.getExpiresAt() != null && Instant.now().isAfter(token.getExpiresAt())) {
            errors.add(new OAuth2Error(
                OAuth2ErrorCodes.INVALID_TOKEN,
                "Token has expired",
                "expiration_validation"
            ));
        }

        // Validate not-before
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

    static class JwtDecoderDelegate implements OAuth2TokenValidator<Jwt> {
        @Override
        public OAuth2TokenValidatorResult validate(Jwt token) {
            // Base validation is done in main JwtDecoder class
            return OAuth2TokenValidatorResult.success();
        }
    }
}