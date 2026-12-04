package com.attendance.identity.infrastructure.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;

import com.attendance.identity.application.RoleResolver;
import com.attendance.shared.config.AttendanceProperties;

/**
 * <h2>Propósito</h2>
 * Escenarios de {@code DomainRestrictedOidcUserService}. El registro de prueba no tiene endpoint de
 * userinfo, así que el usuario se arma solo con el ID token, sin red.
 */
class DomainRestrictedOidcUserServiceTest {

    private static final Instant NOW = Instant.parse("2026-03-04T12:00:00Z");

    private static final AttendanceProperties PROPERTIES = new AttendanceProperties("Institución",
            List.of("udea.edu.co"), new AttendanceProperties.Qr(20, 1, 120, 480), List.of("profe@udea.edu.co"),
            new AttendanceProperties.Session(240), ZoneOffset.UTC);

    private final DomainRestrictedOidcUserService service = service(true);

    @Test
    void acceptsVerifiedEmailFromAllowedDomain() {
        assertThat(service.loadUser(request("ana@udea.edu.co", true)).getEmail()).isEqualTo("ana@udea.edu.co");
    }

    @Test
    void rejectsEmailFromAnotherDomain() {
        assertRejected(request("ana@gmail.com", true), DomainRestrictedOidcUserService.EMAIL_DOMAIN_NOT_ALLOWED);
    }

    @Test
    void rejectsUnverifiedEmailEvenFromAllowedDomain() {
        assertRejected(request("ana@udea.edu.co", false), DomainRestrictedOidcUserService.EMAIL_NOT_VERIFIED);
    }

    @Test
    void rejectsMissingOrMalformedEmail() {
        assertRejected(request("sin-arroba", true), DomainRestrictedOidcUserService.INVALID_EMAIL);
    }

    @Test
    void rejectsEmailWithoutVerifiedClaimByDefault() {
        assertRejected(request("ana@udea.edu.co", null), DomainRestrictedOidcUserService.EMAIL_NOT_VERIFIED);
    }

    @Test
    void acceptsEmailWithoutVerifiedClaimWhenConfiguredSo() {
        assertThat(service(false).loadUser(request("ana@udea.edu.co", null)).getEmail()).isEqualTo("ana@udea.edu.co");
        assertThatThrownBy(() -> service(false).loadUser(request("ana@udea.edu.co", false)))
                .isInstanceOf(OAuth2AuthenticationException.class);
    }

    @Test
    void instructorGetsInstructorAuthorityAtLogin() {
        assertThat(service.loadUser(request("profe@udea.edu.co", true)).getAuthorities())
                .extracting(GrantedAuthority::getAuthority).contains("ROLE_INSTRUCTOR");
    }

    @Test
    void participantDoesNotGetInstructorAuthority() {
        assertThat(service.loadUser(request("ana@udea.edu.co", true)).getAuthorities())
                .extracting(GrantedAuthority::getAuthority).doesNotContain("ROLE_INSTRUCTOR");
    }

    private static DomainRestrictedOidcUserService service(boolean requireVerifiedEmail) {
        return new DomainRestrictedOidcUserService(PROPERTIES, new LoginProperties(requireVerifiedEmail),
                new RoleResolver(email -> false, PROPERTIES));
    }

    private void assertRejected(OidcUserRequest request, String errorCode) {
        assertThatThrownBy(() -> service.loadUser(request))
                .isInstanceOfSatisfying(OAuth2AuthenticationException.class,
                        e -> assertThat(e.getError().getErrorCode()).isEqualTo(errorCode));
    }

    private static OidcUserRequest request(String email, Boolean verified) {
        final ClientRegistration registration = ClientRegistration.withRegistrationId("oidc")
                .clientId("client-id")
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .redirectUri("{baseUrl}/login/oauth2/code/{registrationId}")
                .scope("openid", "email")
                .authorizationUri("https://idp.example.com/authorize")
                .tokenUri("https://idp.example.com/token")
                .build();
        final OAuth2AccessToken accessToken = new OAuth2AccessToken(OAuth2AccessToken.TokenType.BEARER, "token",
                NOW, NOW.plusSeconds(60), Set.of("openid", "email"));
        final OidcIdToken.Builder idToken = OidcIdToken.withTokenValue("id-token")
                .subject("sub-1")
                .claim("email", email)
                .issuedAt(NOW)
                .expiresAt(NOW.plusSeconds(60));
        if (verified != null) {
            idToken.claim("email_verified", verified);
        }
        return new OidcUserRequest(registration, accessToken, idToken.build());
    }
}
