package com.attendance.identity.infrastructure.security;

import java.util.Optional;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Component;

import com.attendance.identity.api.Role;
import com.attendance.identity.application.port.out.AuthenticatedUserProvider;
import com.attendance.shared.domain.EmailAddress;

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
