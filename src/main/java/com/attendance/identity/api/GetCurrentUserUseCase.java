package com.attendance.identity.api;

import java.util.Optional;

public interface GetCurrentUserUseCase {

    Optional<CurrentUser> currentUser();
}
