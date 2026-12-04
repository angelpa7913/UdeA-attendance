package com.attendance.attendance.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.attendance.attendance.api.CheckInPreparation;
import com.attendance.attendance.api.RegistrationResult;
import com.attendance.session.api.ValidateTokenUseCase;
import com.attendance.session.api.ValidatedSession;

/**
 * <h2>Propósito</h2>
 * Escenarios de {@code PrepareCheckInService}: validar el QR al escanearlo, sin registrar nada.
 */
class PrepareCheckInServiceTest {

    private static final String TOKEN = "1.50.firma";
    private static final Instant NOW = Instant.ofEpochSecond(1_000);

    @Test
    void validTokenOfOpenSessionIsReadyWithServerScanInstant() {
        assertThat(service(Optional.of(new ValidatedSession(1L, 9L, true))).prepare(TOKEN))
                .isEqualTo(new CheckInPreparation.Ready(NOW));
    }

    @Test
    void invalidTokenIsRejected() {
        assertThat(service(Optional.empty()).prepare(TOKEN))
                .isEqualTo(new CheckInPreparation.Rejected(new RegistrationResult.InvalidToken()));
    }

    @Test
    void closedSessionIsRejected() {
        assertThat(service(Optional.of(new ValidatedSession(1L, 9L, false))).prepare(TOKEN))
                .isEqualTo(new CheckInPreparation.Rejected(new RegistrationResult.SessionClosed()));
    }

    private static PrepareCheckInService service(Optional<ValidatedSession> validated) {
        final ValidateTokenUseCase validateToken = new ValidateTokenUseCase() {
            @Override
            public Optional<ValidatedSession> validate(String rawToken) {
                return validateAt(rawToken, NOW);
            }

            @Override
            public Optional<ValidatedSession> validateAt(String rawToken, Instant scannedAt) {
                return TOKEN.equals(rawToken) && NOW.equals(scannedAt) ? validated : Optional.empty();
            }
        };
        return new PrepareCheckInService(validateToken, Clock.fixed(NOW, ZoneOffset.UTC));
    }
}
