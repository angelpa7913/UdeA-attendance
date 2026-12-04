package com.attendance.session.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.attendance.session.api.CurrentToken;
import com.attendance.session.application.port.out.SessionRepository;
import com.attendance.session.domain.ClassSession;
import com.attendance.session.domain.QrToken;
import com.attendance.session.infrastructure.crypto.HmacTokenSigner;
import com.attendance.session.domain.QrPolicy;
import com.attendance.session.infrastructure.config.TokenKeyProperties;
import com.attendance.session.domain.SessionPolicy;

/**
 * <h2>Propósito</h2>
 * Escenarios de {@code CloseSessionService}, {@code GetCurrentTokenService} y
 * {@code CheckSessionOwnershipService}: solo el dueño opera su sesión y una sesión vencida ya no da QR.
 */
class SessionServicesTest {

    private static final long SESSION_ID = 1L;
    private static final String OWNER = "profe@x.com";
    private static final String SECRET = "c2VjcmV0by1kZS1wcnVlYmEtZGUtMzItYnl0ZXMtISE=";
    private static final Instant NOW = Instant.ofEpochSecond(1_000_000);
    private static final int MAX_MINUTES = 240;
    private static final int WINDOW_SECONDS = 20;
    private static final SessionPolicy SESSION_POLICY = new SessionPolicy(Duration.ofMinutes(MAX_MINUTES));
    private static final QrPolicy QR_POLICY = new QrPolicy(WINDOW_SECONDS, 1);
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    private final SingleSession repository = new SingleSession();
    private final HmacTokenSigner signer = new HmacTokenSigner(new TokenKeyProperties("clave-maestra-de-pruebas-0123456789abcdef"));

    @Test
    void ownerClosesSessionAtCurrentInstant() {
        repository.stored = openedAt(NOW.minusSeconds(60));
        assertThat(new CloseSessionService(repository, SESSION_POLICY, CLOCK).close(SESSION_ID, OWNER)).isTrue();
        assertThat(repository.stored.closedAt()).contains(NOW);
    }

    @Test
    void otherInstructorCannotCloseTheSession() {
        repository.stored = openedAt(NOW.minusSeconds(60));
        assertThat(new CloseSessionService(repository, SESSION_POLICY, CLOCK).close(SESSION_ID, "otra@x.com")).isFalse();
        assertThat(repository.stored.isOpen()).isTrue();
    }

    @Test
    void closingUnknownSessionReturnsFalse() {
        assertThat(new CloseSessionService(repository, SESSION_POLICY, CLOCK).close(SESSION_ID, OWNER)).isFalse();
    }

    @Test
    void ownerGetsSignedTokenForCurrentWindow() {
        repository.stored = openedAt(NOW.minusSeconds(60));
        final CurrentToken token = tokenService().currentToken(SESSION_ID, OWNER).orElseThrow();
        final QrToken parsed = QrToken.parse(token.value()).orElseThrow();
        assertThat(parsed.window()).isEqualTo(NOW.getEpochSecond() / WINDOW_SECONDS);
        assertThat(signer.verify(parsed.signedData(), parsed.signature(), SECRET)).isTrue();
        assertThat(token.expiresAt()).isEqualTo(Instant.ofEpochSecond((parsed.window() + 1) * WINDOW_SECONDS));
    }

    @Test
    void noTokenForOtherInstructorOrExpiredSession() {
        repository.stored = openedAt(NOW.minusSeconds(60));
        assertThat(tokenService().currentToken(SESSION_ID, "otra@x.com")).isEmpty();
        repository.stored = openedAt(NOW.minus(Duration.ofMinutes(MAX_MINUTES)));
        assertThat(tokenService().currentToken(SESSION_ID, OWNER)).isEmpty();
    }

    @Test
    void ownershipDoesNotRequireAnOpenSession() {
        repository.stored = openedAt(NOW.minus(Duration.ofDays(1))).close(NOW.minusSeconds(10));
        final CheckSessionOwnershipService ownership = new CheckSessionOwnershipService(repository);
        assertThat(ownership.isOwner(SESSION_ID, "Profe@X.com")).isTrue();
        assertThat(ownership.isOwner(SESSION_ID, "otra@x.com")).isFalse();
        assertThat(ownership.isOwner(2L, OWNER)).isFalse();
    }

    private GetCurrentTokenService tokenService() {
        return new GetCurrentTokenService(repository, signer, SESSION_POLICY, QR_POLICY, CLOCK);
    }

    private static ClassSession openedAt(Instant openedAt) {
        return ClassSession.restore(SESSION_ID, 9L, OWNER, SECRET, openedAt, null);
    }

    private static final class SingleSession implements SessionRepository {

        private ClassSession stored;

        @Override
        public ClassSession save(ClassSession session) {
            stored = session;
            return session;
        }

        @Override
        public Optional<ClassSession> findById(long id) {
            return id == SESSION_ID ? Optional.ofNullable(stored) : Optional.empty();
        }

        @Override
        public Optional<ClassSession> findOpenByCourse(long courseId) {
            return Optional.ofNullable(stored).filter(ClassSession::isOpen);
        }

        @Override
        public Optional<ClassSession> saveNewOpen(ClassSession session) {
            return Optional.of(save(session));
        }
    }
}
