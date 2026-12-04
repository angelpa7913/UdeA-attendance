package com.attendance.session.application;

import java.time.Clock;
import java.time.Instant;
import java.util.Optional;

import org.springframework.stereotype.Service;

import com.attendance.session.api.ValidatedSession;
import com.attendance.session.api.ValidateTokenUseCase;
import com.attendance.session.application.port.out.SessionRepository;
import com.attendance.session.application.port.out.TokenSigner;
import com.attendance.session.domain.ClassSession;
import com.attendance.session.domain.QrPolicy;
import com.attendance.session.domain.QrToken;
import com.attendance.session.domain.SessionPolicy;

/**
 * <h2>Propósito</h2>
 * Implementa {@code ValidateTokenUseCase}: formato → sesión existe → firma → ventana.
 *
 * <h2>Responsabilidad SOLID</h2>
 * S: un caso de uso. Métodos cortos con retornos tempranos.<br>
 *
 * <h2>Entradas / salidas</h2>
 * <ul>
 *   <li>Entrada: token crudo.</li>
 *   <li>Salida: {@code Optional<ValidatedSession>}.</li>
 * </ul>
 *
 * <h2>Depende de</h2>
 * <ul>
 *   <li>{@code SessionRepository}, {@code TokenSigner} (port.out)</li>
 *   <li>{@code AttendanceProperties}</li>
 *   <li>{@code Clock}</li>
 * </ul>
 */
@Service
public class ValidateTokenService implements ValidateTokenUseCase {

    private final SessionRepository sessionRepository;
    private final TokenSigner tokenSigner;
    private final SessionPolicy sessionPolicy;
    private final QrPolicy qrPolicy;
    private final Clock clock;

    public ValidateTokenService(SessionRepository sessionRepository, TokenSigner tokenSigner,
            SessionPolicy sessionPolicy, QrPolicy qrPolicy, Clock clock) {
        this.sessionRepository = sessionRepository;
        this.tokenSigner = tokenSigner;
        this.sessionPolicy = sessionPolicy;
        this.qrPolicy = qrPolicy;
        this.clock = clock;
    }

    @Override
    public Optional<ValidatedSession> validate(String rawToken) {
        return validateAt(rawToken, clock.instant());
    }

    @Override
    public Optional<ValidatedSession> validateAt(String rawToken, Instant scannedAt) {
        return QrToken.parse(rawToken).flatMap(token -> validate(token, scannedAt));
    }

    private Optional<ValidatedSession> validate(QrToken token, Instant scannedAt) {
        return sessionRepository.findById(token.sessionId())
                // SECURITY: la firma va antes que la ventana y el estado, para no revelar nada sin firma válida.
                .filter(session -> tokenSigner.verify(token.signedData(), token.signature(), session.secret()))
                .filter(session -> qrPolicy.accepts(token.window(), scannedAt))
                .map(session -> toValidated(token, session));
    }

    // "open" es el estado de ahora (no del escaneo) e incluye el vencimiento por duración máxima.
    private ValidatedSession toValidated(QrToken token, ClassSession session) {
        final boolean open = sessionPolicy.isOpen(session, clock.instant());
        return new ValidatedSession(token.sessionId(), session.courseId(), open);
    }
}
