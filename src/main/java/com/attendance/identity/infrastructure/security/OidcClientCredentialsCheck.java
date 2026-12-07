package com.attendance.identity.infrastructure.security;

import org.springframework.boot.autoconfigure.security.oauth2.client.OAuth2ClientProperties;
import org.springframework.stereotype.Component;

@Component
public class OidcClientCredentialsCheck {

    private static final String UNRESOLVED_PLACEHOLDER = "${";

    public OidcClientCredentialsCheck(OAuth2ClientProperties properties) {
        properties.getRegistration().forEach(OidcClientCredentialsCheck::requireCredentials);
    }

    private static void requireCredentials(String registrationId, OAuth2ClientProperties.Registration registration) {
        require(registration.getClientId(), "client-id (OIDC_CLIENT_ID)", registrationId);
        require(registration.getClientSecret(), "client-secret (OIDC_CLIENT_SECRET)", registrationId);
    }

    private static void require(String value, String name, String registrationId) {
        if (value == null || value.isBlank() || value.contains(UNRESOLVED_PLACEHOLDER)) {
            throw new IllegalStateException("Falta configurar " + name + " del registro OIDC '" + registrationId + "'");
        }
    }
}
