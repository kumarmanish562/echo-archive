package com.echoarchive.interoperability.infrastructure.security;

import com.echoarchive.interoperability.domain.model.InteroperabilityEnums.AuthenticationType;
import com.echoarchive.interoperability.domain.model.InteroperabilityModels.IntegrationConnection;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

public final class AdapterAuthHeaderSupport {

    private AdapterAuthHeaderSupport() {}

    public static Map<String, String> buildAuthHeaders(IntegrationConnection connection, String resolvedSecret) {
        Map<String, String> headers = new HashMap<>();
        if (connection == null || resolvedSecret == null || resolvedSecret.isBlank()) {
            return headers;
        }
        AuthenticationType type = connection.authenticationType();
        if (type == AuthenticationType.BEARER_TOKEN || type == AuthenticationType.OAUTH2_CLIENT) {
            headers.put("Authorization", "Bearer " + resolvedSecret);
        } else if (type == AuthenticationType.API_KEY) {
            headers.put("X-API-Key", resolvedSecret);
        } else if (type == AuthenticationType.BASIC_AUTH) {
            String encoded = Base64.getEncoder().encodeToString(resolvedSecret.getBytes(StandardCharsets.UTF_8));
            headers.put("Authorization", "Basic " + encoded);
        }
        return headers;
    }
}
