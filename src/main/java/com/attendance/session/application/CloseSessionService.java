package com.attendance.session.application;

import java.time.Clock;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.attendance.session.api.CloseSessionUseCase;
import com.attendance.session.application.port.out.SessionRepository;
import com.attendance.session.domain.SessionPolicy;

/**
 * <h2>Propósito</h2>
 * Implementa {@code CloseSessionUseCase}.
 *
 * <h2>Responsabilidad SOLID</h2>
 * S: un caso de uso.<br>
 *
 * <h2>Entradas / salidas</h2>
 * <ul>
 *   <li>Entrada: sessionId, instructorEmail.</li>
 *   <li>Salida: {@code boolean}.</li>
 * </ul>
 *
 * <h2>Depende de</h2>
 * <ul>
 *   <li>{@code SessionRepository} (port.out)</li>
 *   <li>{@code Clock}</li>
 * </ul>
 */
@Service
public class CloseSessionService implements CloseSessionUseCase {

    private static final Logger LOG = LoggerFactory.getLogger(CloseSessionService.class);

    private final SessionRepository sessionRepository;
    private final SessionPolicy sessionPolicy;
    private final Clock clock;

    public CloseSessionService(SessionRepository sessionRepository, SessionPolicy sessionPolicy, Clock clock) {
        this.sessionRepository = sessionRepository;
        this.sessionPolicy = sessionPolicy;
        this.clock = clock;
    }

    @Override
    public boolean close(long sessionId, String instructorEmail) {
        final boolean closed = sessionRepository.findById(sessionId)
                // SECURITY: solo el dueño de la sesión puede cerrarla.
                .filter(session -> session.isOwnedBy(instructorEmail))
                // Si ya había vencido, queda cerrada en el instante del vencimiento, no en el de ahora.
                .map(session -> sessionRepository.save(sessionPolicy.close(session, clock.instant())))
                .isPresent();
        if (closed) {
            LOG.info("Sesión {} cerrada", sessionId);
        } else {
            LOG.warn("Cierre de la sesión {} rechazado: no existe o no es del instructor que lo pidió", sessionId);
        }
        return closed;
    }
}
