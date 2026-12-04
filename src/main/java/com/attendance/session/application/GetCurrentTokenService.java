package com.attendance.session.application;

import java.time.Clock;
import java.util.Optional;

import org.springframework.stereotype.Service;

import com.attendance.session.api.CurrentToken;
import com.attendance.session.api.GetCurrentTokenUseCase;
import com.attendance.session.application.port.out.SessionRepository;
import com.attendance.session.application.port.out.TokenSigner;
import com.attendance.session.domain.ClassSession;
import com.attendance.session.domain.QrPolicy;
import com.attendance.session.domain.QrToken;
import com.attendance.session.domain.SessionPolicy;
import com.attendance.session.domain.TimeWindow;

/**
 * <h2>Propósito</h2>
 * Implementa {@code GetCurrentTokenUseCase}: calcula el token de la ventana actual.
 *
 * <h2>Responsabilidad SOLID</h2>
 * S: un caso de uso. Sin hilos ni bucles: cada petición calcula el token del momento.<br>
 *
 * <h2>Entradas / salidas</h2>
 * <ul>
 *   <li>Entrada: sessionId, instructorEmail.</li>
 *   <li>Salida: {@code Optional<CurrentToken>}.</li>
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
public class GetCurrentTokenService implements GetCurrentTokenUseCase {

    private final SessionRepository sessionRepository;
    private final TokenSigner tokenSigner;
    private final SessionPolicy sessionPolicy;
    private final QrPolicy qrPolicy;
    private final Clock clock;

    public GetCurrentTokenService(SessionRepository sessionRepository, TokenSigner tokenSigner,
            SessionPolicy sessionPolicy, QrPolicy qrPolicy, Clock clock) {
        this.sessionRepository = sessionRepository;
        this.tokenSigner = tokenSigner;
        this.sessionPolicy = sessionPolicy;
        this.qrPolicy = qrPolicy;
        this.clock = clock;
    }

    @Override
    public Optional<CurrentToken> currentToken(long sessionId, String instructorEmail) {
        return sessionRepository.findById(sessionId)
                // Una sesión vencida por duración máxima ya no genera QR (la proyección deja de mostrarlo).
                .filter(session -> sessionPolicy.isOpen(session, clock.instant()))
                .filter(session -> session.isOwnedBy(instructorEmail))
                .map(this::tokenFor);
    }

    private CurrentToken tokenFor(ClassSession session) {
        final long sessionId = session.id().orElseThrow();
        final TimeWindow window = qrPolicy.windowAt(clock.instant());
        final String data = QrToken.signedData(sessionId, window.number());
        final String signature = tokenSigner.sign(data, session.secret());
        final QrToken token = new QrToken(sessionId, window.number(), signature);
        return new CurrentToken(token.serialize(), qrPolicy.endOf(window));
    }
}
