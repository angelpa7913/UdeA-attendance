package com.attendance.identity.infrastructure.security;

import java.util.Optional;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Component;

import com.attendance.identity.api.Role;
import com.attendance.identity.application.port.out.AuthenticatedUserProvider;
import com.attendance.shared.domain.EmailAddress;

/**
 * <h2>Propósito</h2>
 * Implementa {@code AuthenticatedUserProvider} leyendo el {@code OidcUser} del {@code SecurityContext}.
 *
 * <h2>Responsabilidad SOLID</h2>
 * D/L: adaptador intercambiable; es lo único que sabe de Spring Security.<br>
 *
 * <h2>Entradas / salidas</h2>
 * <ul>
 *   <li>Entrada: {@code SecurityContextHolder} (implícito).</li>
 *   <li>Salida: {@code Optional} con sub, email, nombre y el rol (authority asignada al iniciar sesión).</li>
 * </ul>
 *
 * <h2>Depende de</h2>
 * <ul>
 *   <li>{@code AuthenticatedUserProvider} (port.out)</li>
 * </ul>
 */
@Component
public class OidcAuthenticatedUserProvider implements AuthenticatedUserProvider {

    @Override
    public Optional<AuthenticatedUser> authenticatedUser() {
        final Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof OidcUser user)) {
            return Optional.empty();
        }
        final Role role = RoleAuthorities.roleOf(authentication.getAuthorities());
        return EmailAddress.parse(user.getEmail()).map(email -> toAuthenticatedUser(user, email.value(), role));
    }

    private static AuthenticatedUser toAuthenticatedUser(OidcUser user, String email, Role role) {
        final String fullName = user.getFullName();
        final String displayName = fullName == null || fullName.isBlank() ? email : fullName;
        return new AuthenticatedUser(user.getSubject(), email, displayName, role);
    }
}
