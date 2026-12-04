package com.attendance.attendance.application;

import java.time.Clock;
import java.time.Instant;

import org.springframework.stereotype.Service;

import com.attendance.attendance.api.CheckInPreparation;
import com.attendance.attendance.api.PrepareCheckInUseCase;
import com.attendance.attendance.api.RegistrationResult;
import com.attendance.session.api.ValidateTokenUseCase;
import com.attendance.session.api.ValidatedSession;

/**
 * <h2>Propósito</h2>
 * Implementa {@code PrepareCheckInUseCase}: valida el token ahora y fija el instante del escaneo.
 *
 * <h2>Responsabilidad SOLID</h2>
 * S: un caso de uso. D: el token lo valida el módulo {@code session} a través de su api.
 *
 * <h2>Depende de</h2>
 * <ul>
 *   <li>{@code session.api.ValidateTokenUseCase}</li>
 *   <li>{@code java.time.Clock}</li>
 * </ul>
 */
@Service
public class PrepareCheckInService implements PrepareCheckInUseCase {

    private final ValidateTokenUseCase validateToken;
    private final Clock clock;

    public PrepareCheckInService(ValidateTokenUseCase validateToken, Clock clock) {
        this.validateToken = validateToken;
        this.clock = clock;
    }

    // SECURITY: el instante del escaneo lo fija el servidor, nunca el cliente.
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
