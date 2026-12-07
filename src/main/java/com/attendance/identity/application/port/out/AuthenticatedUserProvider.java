package com.attendance.identity.application.port.out;

import java.util.Optional;

import com.attendance.identity.api.Role;

public interface AuthenticatedUserProvider {

    Optional<AuthenticatedUser> authenticatedUser();

    record AuthenticatedUser(String id, String email, String displayName, Role role) {
    }
}
