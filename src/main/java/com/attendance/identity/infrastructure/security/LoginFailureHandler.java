package com.attendance.identity.infrastructure.security;

import java.io.IOException;
import java.util.Set;

import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.stereotype.Component;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * <h2>Propósito</h2>
 * Cuando el login falla (dominio no permitido, correo sin verificar, el usuario canceló en el
 * proveedor...), vuelve a la portada con un código que la vista traduce a un mensaje claro, en vez
 * de la página de login genérica de Spring.
 *
 * <h2>Responsabilidad SOLID</h2>
 * S: solo decide a dónde ir tras un login fallido.<br>
 * O: un rechazo nuevo es un código más en {@code KNOWN_REASONS} y un mensaje en {@code index.html}.
 *
 * <h2>Entradas / salidas</h2>
 * <ul>
 *   <li>Entrada: la {@code AuthenticationException} del login.</li>
 *   <li>Salida: redirección a {@code /?loginError=<código>}.</li>
 * </ul>
 *
 * <p>// SECURITY: solo viajan códigos de una lista cerrada; el mensaje de la excepción (que puede
 * traer datos del proveedor) nunca llega a la URL ni a la vista.
 */
@Component
public class LoginFailureHandler implements AuthenticationFailureHandler {

    /** El usuario canceló o negó el permiso en la pantalla del proveedor (código estándar de OAuth2). */
    static final String ACCESS_DENIED = "access_denied";
    static final String UNKNOWN_REASON = "login_failed";

    private static final String REDIRECT_PATH = "/?loginError=";
    private static final Set<String> KNOWN_REASONS = Set.of(
            DomainRestrictedOidcUserService.EMAIL_DOMAIN_NOT_ALLOWED,
            DomainRestrictedOidcUserService.EMAIL_NOT_VERIFIED,
            DomainRestrictedOidcUserService.INVALID_EMAIL,
            ACCESS_DENIED);

    @Override
    public void onAuthenticationFailure(HttpServletRequest request, HttpServletResponse response,
            AuthenticationException exception) throws IOException {
        response.sendRedirect(request.getContextPath() + REDIRECT_PATH + reasonOf(exception));
    }

    static String reasonOf(AuthenticationException exception) {
        if (exception instanceof OAuth2AuthenticationException oauth
                && KNOWN_REASONS.contains(oauth.getError().getErrorCode())) {
            return oauth.getError().getErrorCode();
        }
        return UNKNOWN_REASON;
    }
}
