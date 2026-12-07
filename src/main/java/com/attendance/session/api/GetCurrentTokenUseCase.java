package com.attendance.session.api;

import java.util.Optional;

public interface GetCurrentTokenUseCase {

    Optional<CurrentToken> currentToken(long sessionId, String instructorEmail);
}
