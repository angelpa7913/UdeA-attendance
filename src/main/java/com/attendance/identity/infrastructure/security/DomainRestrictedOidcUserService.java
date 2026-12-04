package com.attendance.identity.infrastructure.security;

import java.util.HashSet;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Component;

import com.attendance.identity.api.Role;
import com.attendance.identity.application.RoleResolver;
import com.attendance.shared.config.AttendanceProperties;
import com.attendance.shared.domain.EmailAddress;
import com.attendance.shared.domain.EmailDomainPolicy;

/**
 * <h2>Propósito</h2>
 * Carga el usuario OIDC, rechaza el login si el correo no está verificado o su dominio no está
 * permitido, y le asigna el rol (authority {@code ROLE_INSTRUCTOR}) una sola vez, al iniciar sesión.
 *
 * <h2>Responsabilidad SOLID</h2>
 * S: filtra el login y adjunta el rol; las reglas están en {@code EmailDomainPolicy} y {@code RoleResolver}.<br>
 * L: es un {@code OidcUserService} sustituible por el de Spring.<br>
 *
 * <h2>Entradas / salidas</h2>
 * <ul>
 *   <li>Entrada: {@code OidcUserRequest}.</li>
 *   <li>Salida: {@code OidcUser} o {@code OAuth2AuthenticationException} (es la forma que Spring espera para rechazar).</li>
 * </ul>
 *
 * <h2>Depende de</h2>
 * <ul>
 *   <li>{@code EmailAddress}, {@code EmailDomainPolicy} (shared.domain)</li>
 *   <li>{@code RoleResolver} (application)</li>
 *   <li>{@code AttendanceProperties} (shared), {@code LoginProperties}</li>
 * </ul>
 */
@Component
public class DomainRestrictedOidcUserService implements OAuth2UserService<OidcUserRequest, OidcUser> {

    // Visibles en el paquete: LoginFailureHandler traduce estos códigos a mensajes para el usuario.
    static final String INVALID_EMAIL = "invalid_email";
    static final String EMAIL_NOT_VERIFIED = "email_not_verified";
    static final String EMAIL_DOMAIN_NOT_ALLOWED = "email_domain_not_allowed";

    private static final Logger LOG = LoggerFactory.getLogger(DomainRestrictedOidcUserService.class);

    private final OidcUserService delegate = new OidcUserService();
    private final EmailDomainPolicy emailDomainPolicy;
    private final RoleResolver roleResolver;
    private final boolean requireVerifiedEmail;

    public DomainRestrictedOidcUserService(AttendanceProperties properties, LoginProperties loginProperties,
            RoleResolver roleResolver) {
        this.emailDomainPolicy = new EmailDomainPolicy(properties.allowedEmailDomains());
        this.roleResolver = roleResolver;
        this.requireVerifiedEmail = loginProperties.requireVerifiedEmail();
    }

    @Override
    public OidcUser loadUser(OidcUserRequest userRequest) {
        final OidcUser user = delegate.loadUser(userRequest);
        final EmailAddress email = EmailAddress.parse(user.getEmail())
                .orElseThrow(() -> rejection(INVALID_EMAIL, "sub " + user.getSubject()));
        // SECURITY: un correo no verificado no prueba pertenencia al dominio. Por defecto también se
        // rechaza si el proveedor no envía el claim (ver LoginProperties).
        if (!isVerified(user.getEmailVerified())) {
            throw rejection(EMAIL_NOT_VERIFIED, "dominio " + email.domain());
        }
        // SECURITY: solo entran correos de los dominios configurados.
        if (!emailDomainPolicy.isAllowed(email)) {
            throw rejection(EMAIL_DOMAIN_NOT_ALLOWED, "dominio " + email.domain());
        }
        return withRole(user, roleResolver.roleOf(email.value()));
    }

    private boolean isVerified(Boolean emailVerified) {
        return requireVerifiedEmail ? Boolean.TRUE.equals(emailVerified) : !Boolean.FALSE.equals(emailVerified);
    }

    // SECURITY: el rol queda como authority; SecurityConfig lo exige para /instructor/**.
    private static OidcUser withRole(OidcUser user, Role role) {
        if (role != Role.INSTRUCTOR) {
            return user;
        }
        final Set<GrantedAuthority> authorities = new HashSet<>(user.getAuthorities());
        authorities.add(RoleAuthorities.instructor());
        return new DefaultOidcUser(authorities, user.getIdToken(), user.getUserInfo());
    }

    // SECURITY: el log lleva el código y el dominio (o el sub), nunca el correo completo ni el token.
    private static OAuth2AuthenticationException rejection(String errorCode, String detail) {
        LOG.warn("Login rechazado ({}): {}", errorCode, detail);
        return new OAuth2AuthenticationException(new OAuth2Error(errorCode), errorCode);
    }
}
