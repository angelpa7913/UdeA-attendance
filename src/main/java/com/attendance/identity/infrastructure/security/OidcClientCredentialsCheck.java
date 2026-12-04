package com.attendance.identity.infrastructure.security;

import org.springframework.boot.autoconfigure.security.oauth2.client.OAuth2ClientProperties;
import org.springframework.stereotype.Component;

/**
 * <h2>Propósito</h2>
 * Impide que la aplicación arranque sin las credenciales del proveedor de login
 * ({@code OIDC_CLIENT_ID} / {@code OIDC_CLIENT_SECRET}).
 *
 * <h2>Por qué existe</h2>
 * Si faltan esas variables, Spring deja el texto literal {@code ${OIDC_CLIENT_ID}} y la aplicación
 * arranca igual: el error ({@code invalid_client}) aparece recién cuando el primer usuario intenta
 * entrar. Fallar al arrancar hace visible el problema en el despliegue.
 *
 * <h2>Responsabilidad SOLID</h2>
 * S: solo valida configuración, una vez, al crear el bean.<br>
 * O: revisa todos los registros configurados, sin conocer el proveedor.
 *
 * <h2>Entradas / salidas</h2>
 * <ul>
 *   <li>Entrada: {@code OAuth2ClientProperties} (lo que Spring leyó de {@code spring.security.oauth2.client}).</li>
 *   <li>Salida: nada; lanza {@code IllegalStateException} si falta un valor.</li>
 * </ul>
 *
 * <h2>Depende de</h2>
 * <ul>
 *   <li>Spring Boot (autoconfiguración de OAuth2 client).</li>
 * </ul>
 */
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
