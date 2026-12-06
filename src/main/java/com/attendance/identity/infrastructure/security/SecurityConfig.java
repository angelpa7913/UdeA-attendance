package com.attendance.identity.infrastructure.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.DefaultOAuth2AuthorizationRequestResolver;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizationRequestRedirectFilter;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizationRequestResolver;
import org.springframework.security.web.SecurityFilterChain;

import com.attendance.identity.api.Role;

/**
 * <h2>Propósito</h2>
 * Configura Spring Security: rutas públicas y protegidas, login OAuth2/OIDC, logout y cabeceras
 * (incluida la {@code Content-Security-Policy}).
 *
 * <h2>Responsabilidad SOLID</h2>
 * S: solo reglas de acceso HTTP, incluido el rol para {@code /instructor/**}. La autorización fina
 * (¿es dueño del curso?) vive en los casos de uso.<br>
 * O: el proveedor se define en YAML; aquí no aparece Google ni ningún otro.<br>
 *
 * <h2>Entradas / salidas</h2>
 * <ul>
 *   <li>Entrada: {@code HttpSecurity}.</li>
 *   <li>Salida: bean {@code SecurityFilterChain}.</li>
 * </ul>
 *
 * <h2>Depende de</h2>
 * <ul>
 *   <li>{@code DomainRestrictedOidcUserService}</li>
 *   <li>{@code LoginFailureHandler}: login fallido → portada con un mensaje claro</li>
 * </ul>
 */
@Configuration(proxyBeanMethods = false)
@EnableWebSecurity
public class SecurityConfig {

    /** Id del registro OIDC en {@code application.yml} ({@code spring.security.oauth2.client.registration.oidc}). */
    public static final String REGISTRATION_ID = "oidc";
    /** Ruta que inicia el login con el proveedor configurado. */
    public static final String LOGIN_PATH =
            OAuth2AuthorizationRequestRedirectFilter.DEFAULT_AUTHORIZATION_REQUEST_BASE_URI + "/" + REGISTRATION_ID;

    // "/attend" es pública para validar el QR antes del login (vence en segundos); "/attend/confirm",
    // que es la que registra, sigue protegida.
    private static final String[] PUBLIC_PATHS = {"/", "/attend", "/css/**", "/js/**", "/favicon.svg", "/error"};
    private static final String INSTRUCTOR_PATHS = "/instructor/**";
    private static final String LOGOUT_SUCCESS_URL = "/";
    private static final String SESSION_COOKIE = "JSESSIONID";
    private static final String PROMPT_PARAMETER = "prompt";
    private static final String SELECT_ACCOUNT = "select_account";
    // SECURITY: defensa en profundidad contra XSS. La app no usa scripts ni estilos en línea, ni
    // recursos de otros orígenes; tampoco debe mostrarse dentro de un iframe ajeno.
    private static final String CONTENT_SECURITY_POLICY =
            "default-src 'self'; img-src 'self'; object-src 'none'; base-uri 'self'; frame-ancestors 'none'";

    // El oauth2Login por defecto vuelve a la URL original, así /attend/confirm continúa tras el login.
    // SECURITY: CSRF queda activo (es el valor por defecto) para todos los formularios POST.
    @Bean
    SecurityFilterChain filterChain(HttpSecurity http, DomainRestrictedOidcUserService userService,
            LoginFailureHandler failureHandler, ClientRegistrationRepository clientRegistrations)
            throws Exception {
        return http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(PUBLIC_PATHS).permitAll()
                        // SECURITY: el rol se asigna al iniciar sesión (DomainRestrictedOidcUserService).
                        // Un endpoint nuevo bajo /instructor/** queda protegido sin acordarse de nada;
                        // los controladores solo comprueban que el recurso sea del instructor.
                        .requestMatchers(INSTRUCTOR_PATHS).hasRole(Role.INSTRUCTOR.name())
                        .anyRequest().authenticated())
                .oauth2Login(login -> login
                        .userInfoEndpoint(info -> info.oidcUserService(userService))
                        .authorizationEndpoint(endpoint -> endpoint
                                .authorizationRequestResolver(accountChooser(clientRegistrations)))
                        .failureHandler(failureHandler))
                // SECURITY: cerrar sesión invalida la sesión HTTP y borra su cookie.
                .logout(logout -> logout
                        .logoutSuccessUrl(LOGOUT_SUCCESS_URL)
                        .invalidateHttpSession(true)
                        .deleteCookies(SESSION_COOKIE))
                .headers(headers -> headers
                        .contentSecurityPolicy(csp -> csp.policyDirectives(CONTENT_SECURITY_POLICY)))
                .build();
    }

    // Pide al proveedor que muestre el selector de cuentas (prompt=select_account, estándar de OIDC).
    // Sin esto, quien entró con una cuenta rechazada (p. ej. su Gmail personal) vuelve a entrar con
    // la misma automáticamente y no puede elegir la institucional.
    private static OAuth2AuthorizationRequestResolver accountChooser(ClientRegistrationRepository registrations) {
        final DefaultOAuth2AuthorizationRequestResolver resolver = new DefaultOAuth2AuthorizationRequestResolver(
                registrations, OAuth2AuthorizationRequestRedirectFilter.DEFAULT_AUTHORIZATION_REQUEST_BASE_URI);
        resolver.setAuthorizationRequestCustomizer(request -> request
                .additionalParameters(parameters -> parameters.put(PROMPT_PARAMETER, SELECT_ACCOUNT)));
        return resolver;
    }
}
