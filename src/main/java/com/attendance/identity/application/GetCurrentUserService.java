package com.attendance.identity.application;

import java.util.Optional;

import org.springframework.stereotype.Service;

import com.attendance.identity.api.CurrentUser;
import com.attendance.identity.api.GetCurrentUserUseCase;
import com.attendance.identity.application.port.out.AuthenticatedUserProvider;
import com.attendance.identity.application.port.out.AuthenticatedUserProvider.AuthenticatedUser;

@Service
public class GetCurrentUserService implements GetCurrentUserUseCase {

    private final AuthenticatedUserProvider authenticatedUserProvider;

    public GetCurrentUserService(AuthenticatedUserProvider authenticatedUserProvider) {
        this.authenticatedUserProvider = authenticatedUserProvider;
    }

    @Override
    public Optional<CurrentUser> currentUser() {
        return authenticatedUserProvider.authenticatedUser().map(GetCurrentUserService::toCurrentUser);
    }

    private static CurrentUser toCurrentUser(AuthenticatedUser user) {
        return new CurrentUser(user.id(), user.email(), user.displayName(), user.role());
    }
}
