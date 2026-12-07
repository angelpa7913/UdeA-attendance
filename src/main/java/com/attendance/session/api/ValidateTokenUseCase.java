package com.attendance.session.api;

import java.time.Instant;
import java.util.Optional;

public interface ValidateTokenUseCase {

    Optional<ValidatedSession> validate(String rawToken);

    Optional<ValidatedSession> validateAt(String rawToken, Instant scannedAt);
}
