package com.attendance.identity.infrastructure.security;

import java.io.IOException;
import java.util.Set;

import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.stereotype.Component;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class LoginFailureHandler implements AuthenticationFailureHandler {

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
