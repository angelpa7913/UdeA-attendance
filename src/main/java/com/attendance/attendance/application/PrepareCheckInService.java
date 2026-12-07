package com.attendance.attendance.application;

import java.time.Clock;
import java.time.Instant;

import org.springframework.stereotype.Service;

import com.attendance.attendance.api.CheckInPreparation;
import com.attendance.attendance.api.PrepareCheckInUseCase;
import com.attendance.attendance.api.RegistrationResult;
import com.attendance.session.api.ValidateTokenUseCase;
import com.attendance.session.api.ValidatedSession;

@Service
public class PrepareCheckInService implements PrepareCheckInUseCase {

    private final ValidateTokenUseCase validateToken;
    private final Clock clock;

    public PrepareCheckInService(ValidateTokenUseCase validateToken, Clock clock) {
        this.validateToken = validateToken;
        this.clock = clock;
    }

    @Override
    public CheckInPreparation prepare(String rawToken) {
        final Instant scannedAt = clock.instant();
        return validateToken.validateAt(rawToken, scannedAt)
                .map(session -> prepare(session, scannedAt))
                .orElseGet(() -> new CheckInPreparation.Rejected(new RegistrationResult.InvalidToken()));
    }

    private static CheckInPreparation prepare(ValidatedSession session, Instant scannedAt) {
        if (!session.open()) {
            return new CheckInPreparation.Rejected(new RegistrationResult.SessionClosed());
        }
        return new CheckInPreparation.Ready(scannedAt);
    }
}
