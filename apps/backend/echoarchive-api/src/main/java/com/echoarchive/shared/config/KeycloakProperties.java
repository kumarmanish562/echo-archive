package com.echoarchive.shared.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Keycloak configuration properties
 */
@ConfigurationProperties(prefix = "keycloak")
public class KeycloakProperties {

    private String issuer;
    private String audience;
    private String realm;
    private String serverUrl;

    public String getIssuer() {
        return issuer;
    }

    public void setIssuer(String issuer) {
        this.issuer = issuer;
    }

    public String getAudience() {
        return audience;
    }

    public void setAudience(String audience) {
        this.audience = audience;
    }

    public String getRealm() {
        return realm;
    }

    public void setRealm(String realm) {
        this.realm = realm;
    }

    public String getServerUrl() {
        return serverUrl;
    }

    public void setServerUrl(String serverUrl) {
        this.serverUrl = serverUrl;
    }
}