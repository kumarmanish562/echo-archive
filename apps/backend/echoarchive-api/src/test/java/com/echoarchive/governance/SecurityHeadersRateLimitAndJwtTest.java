package com.echoarchive.governance;

import com.echoarchive.governance.config.HardeningProperties;
import com.echoarchive.governance.security.LocalBaselineMalwareScanner;
import com.echoarchive.governance.security.RateLimitAndRequestValidationFilter;
import com.echoarchive.governance.security.SensitiveLogRedactor;
import com.echoarchive.governance.security.UploadSecurityValidator;
import com.echoarchive.shared.config.JwtDecoder;
import com.echoarchive.shared.config.KeycloakProperties;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.oauth2.jwt.Jwt;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

class SecurityHeadersRateLimitAndJwtTest {

    @Test
    void jwtDecoderEnforcesAlgorithmSubjectExpirationIssuerAndAudience() {
        KeycloakProperties kp = new KeycloakProperties();
        kp.setIssuer("https://auth.echoarchive.local/realms/echoarchive");
        kp.setAudience("echoarchive-api");
        JwtDecoder decoder = new JwtDecoder(kp);

        Jwt valid = new Jwt(
            "tok", Instant.now().minusSeconds(10), Instant.now().plusSeconds(300),
            Map.of("alg", "RS256"),
            Map.of(
                "sub", "user-123",
                "iss", "https://auth.echoarchive.local/realms/echoarchive",
                "aud", List.of("echoarchive-api")
            )
        );
        assertFalse(decoder.validate(valid).hasErrors());

        Jwt noneAlg = new Jwt(
            "tok", Instant.now().minusSeconds(10), Instant.now().plusSeconds(300),
            Map.of("alg", "none"),
            Map.of(
                "sub", "user-123",
                "iss", "https://auth.echoarchive.local/realms/echoarchive",
                "aud", List.of("echoarchive-api")
            )
        );
        assertTrue(decoder.validate(noneAlg).hasErrors());

        Jwt missingSub = new Jwt(
            "tok", Instant.now().minusSeconds(10), Instant.now().plusSeconds(300),
            Map.of("alg", "RS256"),
            Map.of(
                "iss", "https://auth.echoarchive.local/realms/echoarchive",
                "aud", List.of("echoarchive-api")
            )
        );
        assertTrue(decoder.validate(missingSub).hasErrors());

        Jwt expired = new Jwt(
            "tok", Instant.now().minusSeconds(600), Instant.now().minusSeconds(10),
            Map.of("alg", "RS256"),
            Map.of(
                "sub", "user-123",
                "iss", "https://auth.echoarchive.local/realms/echoarchive",
                "aud", List.of("echoarchive-api")
            )
        );
        assertTrue(decoder.validate(expired).hasErrors());
    }

    @Test
    void filterEnforcesRateLimitPaginationBoundsCacheControlAndRedaction() throws Exception {
        HardeningProperties props = new HardeningProperties();
        props.getRateLimit().setAuthPerMinute(2);
        props.getRequestValidation().setMaxPageSize(50);

        RateLimitAndRequestValidationFilter filter = new RateLimitAndRequestValidationFilter(props, null);
        FilterChain chain = mock(FilterChain.class);

        // Oversized page query blocked
        MockHttpServletRequest badPageReq = new MockHttpServletRequest("GET", "/api/v1/records");
        badPageReq.setParameter("size", "500");
        MockHttpServletResponse badPageRes = new MockHttpServletResponse();
        filter.doFilter(badPageReq, badPageRes, chain);
        assertEquals(400, badPageRes.getStatus());
        assertEquals("no-store, no-cache, must-revalidate, private", badPageRes.getHeader("Cache-Control"));

        // Rate limit trips on 3rd attempt
        for (int i = 0; i < 3; i++) {
            MockHttpServletRequest req = new MockHttpServletRequest("POST", "/api/v1/auth/login");
            req.setRemoteAddr("10.10.1.5");
            MockHttpServletResponse res = new MockHttpServletResponse();
            filter.doFilter(req, res, chain);
            if (i < 2) {
                assertEquals(200, res.getStatus());
            } else {
                assertEquals(429, res.getStatus());
                assertNotNull(res.getHeader("Retry-After"));
            }
        }

        String redacted = SensitiveLogRedactor.redact("Authorization: Bearer abc.def.ghi password=topsecret");
        assertFalse(redacted.contains("abc.def.ghi"));
        assertFalse(redacted.contains("topsecret"));
    }

    @Test
    void uploadValidatorBlocksTraversalExecutablesAndZipBombs() throws Exception {
        HardeningProperties props = new HardeningProperties();
        props.getRequestValidation().setMaxZipUncompressedBytes(1024);
        UploadSecurityValidator validator = new UploadSecurityValidator(props, new LocalBaselineMalwareScanner());

        assertThrows(SecurityException.class, () -> validator.validateUploadMetadata("../passwd.pdf", "application/pdf", 100));
        assertThrows(SecurityException.class, () -> validator.validateUploadMetadata("payload.sh", "text/plain", 100));
        assertThrows(IllegalArgumentException.class, () -> validator.validateUploadMetadata("song.mp3", "application/x-msdownload", 100));

        // Zip bomb simulation (> 1024 uncompressed bytes)
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ZipOutputStream zos = new ZipOutputStream(baos)) {
            zos.putNextEntry(new ZipEntry("large.txt"));
            zos.write("X".repeat(2048).getBytes(StandardCharsets.UTF_8));
            zos.closeEntry();
        }
        assertThrows(SecurityException.class, () -> validator.validateZipArchiveSafety(new ByteArrayInputStream(baos.toByteArray())));

        // Zip-slip path traversal check
        ByteArrayOutputStream baos2 = new ByteArrayOutputStream();
        try (ZipOutputStream zos = new ZipOutputStream(baos2)) {
            zos.putNextEntry(new ZipEntry("../../evil.txt"));
            zos.write("ok".getBytes(StandardCharsets.UTF_8));
            zos.closeEntry();
        }
        assertThrows(SecurityException.class, () -> validator.validateZipArchiveSafety(new ByteArrayInputStream(baos2.toByteArray())));
    }
}
