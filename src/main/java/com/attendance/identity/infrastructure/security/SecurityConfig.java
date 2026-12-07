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

@Configuration(proxyBeanMethods = false)
@EnableWebSecurity
public class SecurityConfig {

    public static final String REGISTRATION_ID = "oidc";
    public static final String LOGIN_PATH =
            OAuth2AuthorizationRequestRedirectFilter.DEFAULT_AUTHORIZATION_REQUEST_BASE_URI + "/" + REGISTRATION_ID;

    private static final String[] PUBLIC_PATHS = {"/", "/attend", "/css/**", "/js/**", "/favicon.svg", "/error"};
    private static final String INSTRUCTOR_PATHS = "/instructor/**";
    private static final String LOGOUT_SUCCESS_URL = "/";
    private static final String SESSION_COOKIE = "JSESSIONID";
    private static final String PROMPT_PARAMETER = "prompt";
    private static final String SELECT_ACCOUNT = "select_account";
    private static final String CONTENT_SECURITY_POLICY =
            "default-src 'self'; img-src 'self'; object-src 'none'; base-uri 'self'; frame-ancestors 'none'";

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http, DomainRestrictedOidcUserService userService,
            LoginFailureHandler failureHandler, ClientRegistrationRepository clientRegistrations)
            throws Exception {
        return http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(PUBLIC_PATHS).permitAll()
                        .requestMatchers(INSTRUCTOR_PATHS).hasRole(Role.INSTRUCTOR.name())
                        .anyRequest().authenticated())
                .oauth2Login(login -> login
                        .userInfoEndpoint(info -> info.oidcUserService(userService))
                        .authorizationEndpoint(endpoint -> endpoint
                                .authorizationRequestResolver(accountChooser(clientRegistrations)))
                        .failureHandler(failureHandler))
                .logout(logout -> logout
                        .logoutSuccessUrl(LOGOUT_SUCCESS_URL)
                        .invalidateHttpSession(true)
                        .deleteCookies(SESSION_COOKIE))
                .headers(headers -> headers
                        .contentSecurityPolicy(csp -> csp.policyDirectives(CONTENT_SECURITY_POLICY)))
                .build();
    }

    private static OAuth2AuthorizationRequestResolver accountChooser(ClientRegistrationRepository registrations) {
        final DefaultOAuth2AuthorizationRequestResolver resolver = new DefaultOAuth2AuthorizationRequestResolver(
                registrations, OAuth2AuthorizationRequestRedirectFilter.DEFAULT_AUTHORIZATION_REQUEST_BASE_URI);
        resolver.setAuthorizationRequestCustomizer(request -> request
                .additionalParameters(parameters -> parameters.put(PROMPT_PARAMETER, SELECT_ACCOUNT)));
        return resolver;
    }
}
