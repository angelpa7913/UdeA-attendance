package com.attendance.identity.infrastructure.security;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;

/**
 * <h2>Propósito</h2>
 * Verifica que un login fallido vuelve a la portada con un código de una lista cerrada, y que
 * cualquier otro motivo (o el texto del proveedor) nunca viaja en la URL.
 */
class LoginFailureHandlerTest {

    private final LoginFailureHandler handler = new LoginFailureHandler();

    @Test
    void redirectsWithKnownReasonWhenDomainIsRejected() throws Exception {
        final MockHttpServletResponse response = new MockHttpServletResponse();

        handler.onAuthenticationFailure(new MockHttpServletRequest(), response,
                oauthError(DomainRestrictedOidcUserService.EMAIL_DOMAIN_NOT_ALLOWED));

        assertThat(response.getRedirectedUrl()).isEqualTo("/?loginError=email_domain_not_allowed");
    }

    @Test
    void keepsAccessDeniedWhenUserCancelsAtProvider() {
        assertThat(LoginFailureHandler.reasonOf(oauthError(LoginFailureHandler.ACCESS_DENIED)))
                .isEqualTo(LoginFailureHandler.ACCESS_DENIED);
    }

    @Test
    void hidesUnknownProviderErrorCodes() {
        assertThat(LoginFailureHandler.reasonOf(oauthError("invalid_token_response")))
                .isEqualTo(LoginFailureHandler.UNKNOWN_REASON);
    }

    @Test
    void hidesNonOauthFailures() {
        assertThat(LoginFailureHandler.reasonOf(new BadCredentialsException("detalle interno")))
                .isEqualTo(LoginFailureHandler.UNKNOWN_REASON);
    }

    private static OAuth2AuthenticationException oauthError(String code) {
        return new OAuth2AuthenticationException(new OAuth2Error(code), code);
    }
}
