package com.attendance.identity.infrastructure.security;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.security.oauth2.client.OAuth2ClientProperties;

/**
 * <h2>Propósito</h2>
 * Escenarios de {@code OidcClientCredentialsCheck}: la aplicación no debe arrancar sin credenciales.
 */
class OidcClientCredentialsCheckTest {

    @Test
    void acceptsConfiguredCredentials() {
        assertThatCode(() -> new OidcClientCredentialsCheck(properties("client-id", "secreto")))
                .doesNotThrowAnyException();
    }

    @Test
    void rejectsUnresolvedPlaceholder() {
        assertThatThrownBy(() -> new OidcClientCredentialsCheck(properties("${OIDC_CLIENT_ID}", "secreto")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("OIDC_CLIENT_ID");
    }

    @Test
    void rejectsBlankOrMissingSecret() {
        assertThatThrownBy(() -> new OidcClientCredentialsCheck(properties("client-id", " ")))
                .hasMessageContaining("OIDC_CLIENT_SECRET");
        assertThatThrownBy(() -> new OidcClientCredentialsCheck(properties("client-id", null)))
                .hasMessageContaining("OIDC_CLIENT_SECRET");
    }

    private static OAuth2ClientProperties properties(String clientId, String clientSecret) {
        final OAuth2ClientProperties properties = new OAuth2ClientProperties();
        final OAuth2ClientProperties.Registration registration = new OAuth2ClientProperties.Registration();
        registration.setClientId(clientId);
        registration.setClientSecret(clientSecret);
        properties.getRegistration().put(SecurityConfig.REGISTRATION_ID, registration);
        return properties;
    }
}
