package com.echoarchive.shared.config;

import com.echoarchive.identity.api.IdentityController;
import com.echoarchive.identity.application.IdentityService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Security configuration tests
 */
@WebMvcTest(controllers = {
    IdentityController.class,
    SecurityConfigTest.PublicEndpointsProbeController.class
})
@Import({
    SecurityConfig.class,
    SecurityConfigTest.PublicEndpointsProbeController.class
})
@ActiveProfiles("test")
class SecurityConfigTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private IdentityService identityService;

    @MockBean
    private JwtDecoder jwtDecoder;

    @RestController
    static class PublicEndpointsProbeController {
        @GetMapping(value = "/actuator/health", produces = MediaType.APPLICATION_JSON_VALUE)
        public Map<String, String> health() {
            return Map.of("status", "UP");
        }

        @GetMapping("/swagger-ui/index.html")
        public String swaggerUi() {
            return "swagger-ui";
        }
    }

    @Test
    void healthEndpointIsPublic() throws Exception {
        mockMvc.perform(get("/actuator/health"))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON));
    }

    @Test
    void apiEndpointsRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/users/me"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void swaggerUIIsPublic() throws Exception {
        mockMvc.perform(get("/swagger-ui/index.html"))
            .andExpect(status().isOk());
    }
}