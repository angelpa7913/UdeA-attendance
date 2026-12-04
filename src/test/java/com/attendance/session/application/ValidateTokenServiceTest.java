package com.attendance.session.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.attendance.session.api.ValidatedSession;
import com.attendance.session.application.port.out.SessionRepository;
import com.attendance.session.application.port.out.TokenSigner;
import com.attendance.session.domain.ClassSession;
import com.attendance.session.domain.QrToken;
import com.attendance.session.infrastructure.crypto.HmacTokenSigner;
import com.attendance.session.domain.QrPolicy;
import com.attendance.session.infrastructure.config.TokenKeyProperties;
import com.attendance.session.domain.SessionPolicy;

/**
 * <h2>Propósito</h2>
 * Escenarios de {@code ValidateTokenService} con {@code Clock.fixed} y un {@code TokenSigner} real o fake.
 *
 * <h2>Responsabilidad SOLID</h2>
 * Prueba unitaria: se ejecuta sin levantar Spring (Mockito o adaptadores en memoria).<br>
 *
 * <h2>Entradas / salidas</h2>
 * <ul>
 *   <li>Entrada: escenarios descritos en cada método.</li>
 *   <li>Salida: aserciones sobre el resultado.</li>
 * </ul>
 *
 * <h2>Depende de</h2>
 * <ul>
 *   <li>{@code ValidateTokenService}</li>
 *   <li>{@code SessionRepository} en memoria</li>
 *   <li>{@code HmacTokenSigner} o fake</li>
 * </ul>
 */
class ValidateTokenServiceTest {

    private static final long SESSION_ID = 1L;
    private static final long COURSE_ID = 9L;
    // Base64, como los que produce SecureRandomSecretGenerator.
    private static final String SECRET = "c2VjcmV0by1kZS1wcnVlYmEtZGUtMzItYnl0ZXMtISE=";
    private static final Instant NOW = Instant.ofEpochSecond(1_000);
    private static final long CURRENT_WINDOW = 50L;
    private static final int MAX_DURATION_MINUTES = 240;

    private final TokenSigner signer = new HmacTokenSigner(new TokenKeyProperties("clave-maestra-de-pruebas-0123456789abcdef"));
    private ClassSession stored;
    private ValidateTokenService service;

    @BeforeEach
    void setUp() {
        stored = session(null);
        service = new ValidateTokenService(new SingleSessionRepository(), signer,
                new SessionPolicy(Duration.ofMinutes(MAX_DURATION_MINUTES)), new QrPolicy(20, 1),
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void acceptsTokenFromCurrentWindow() {
        assertThat(service.validate(tokenFor(CURRENT_WINDOW)))
                .contains(new ValidatedSession(SESSION_ID, COURSE_ID, true));
    }

    @Test
    void acceptsTokenWithinTolerance() {
        assertThat(service.validate(tokenFor(CURRENT_WINDOW - 1))).isPresent();
    }

    @Test
    void rejectsTokenOutsideTolerance() {
        assertThat(service.validate(tokenFor(CURRENT_WINDOW - 2))).isEmpty();
    }

    @Test
    void rejectsFutureWindow() {
        assertThat(service.validate(tokenFor(CURRENT_WINDOW + 1))).isEmpty();
    }

    @Test
    void rejectsTamperedSignature() {
        final String token = tokenFor(CURRENT_WINDOW);
        final char replacement = token.endsWith("A") ? 'B' : 'A';

        assertThat(service.validate(token.substring(0, token.length() - 1) + replacement)).isEmpty();
    }

    @Test
    void rejectsUnknownSession() {
        final String data = QrToken.signedData(2L, CURRENT_WINDOW);
        final String token = new QrToken(2L, CURRENT_WINDOW, signer.sign(data, SECRET)).serialize();

        assertThat(service.validate(token)).isEmpty();
    }

    @Test
    void reportsClosedSession() {
        stored = session(NOW);

        assertThat(service.validate(tokenFor(CURRENT_WINDOW)))
                .contains(new ValidatedSession(SESSION_ID, COURSE_ID, false));
    }

    @Test
    void validateAtJudgesWindowAgainstScanInstant() {
        // Ventana 45 vencida respecto a NOW (50), pero vigente en el instante del escaneo.
        final long oldWindow = CURRENT_WINDOW - 5;
        final Instant scannedAt = Instant.ofEpochSecond(oldWindow * 20);

        assertThat(service.validate(tokenFor(oldWindow))).isEmpty();
        assertThat(service.validateAt(tokenFor(oldWindow), scannedAt)).isPresent();
    }

    @Test
    void reportsSessionPastMaxDurationAsClosedEvenIfNobodyClosedIt() {
        // Abierta hace más de la duración máxima y nunca cerrada: el token sigue siendo auténtico,
        // pero la sesión ya no acepta registros.
        final Instant openedLongAgo = NOW.minus(Duration.ofMinutes(MAX_DURATION_MINUTES)).minusSeconds(1);
        stored = ClassSession.restore(SESSION_ID, COURSE_ID, "instructor@x.com", SECRET, openedLongAgo,
                null);

        assertThat(service.validate(tokenFor(CURRENT_WINDOW)))
                .contains(new ValidatedSession(SESSION_ID, COURSE_ID, false));
    }

    private String tokenFor(long window) {
        final String data = QrToken.signedData(SESSION_ID, window);
        return new QrToken(SESSION_ID, window, signer.sign(data, SECRET)).serialize();
    }

    private static ClassSession session(Instant closedAt) {
        return ClassSession.restore(SESSION_ID, COURSE_ID, "instructor@x.com", SECRET, NOW, closedAt);
    }

    private final class SingleSessionRepository implements SessionRepository {

        @Override
        public ClassSession save(ClassSession session) {
            return session;
        }

        @Override
        public Optional<ClassSession> findById(long id) {
            return id == SESSION_ID ? Optional.of(stored) : Optional.empty();
        }

        @Override
        public Optional<ClassSession> findOpenByCourse(long courseId) {
            return Optional.empty();
        }

        @Override
        public Optional<ClassSession> saveNewOpen(ClassSession session) {
            return Optional.of(save(session));
        }
    }
}
