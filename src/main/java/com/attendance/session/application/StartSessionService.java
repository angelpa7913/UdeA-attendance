package com.attendance.session.application;

import java.time.Clock;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.attendance.enrollment.api.CheckInstructorUseCase;
import com.attendance.session.api.StartSessionResult;
import com.attendance.session.api.StartSessionUseCase;
import com.attendance.session.application.port.out.SecretGenerator;
import com.attendance.session.application.port.out.SessionRepository;
import com.attendance.session.domain.ClassSession;
import com.attendance.session.domain.SessionPolicy;

/**
 * <h2>Propósito</h2>
 * Implementa {@code StartSessionUseCase}: verifica que el instructor sea dueño del curso y abre la sesión.
 *
 * <h2>Responsabilidad SOLID</h2>
 * S: un caso de uso. D: puertos por constructor.<br>
 * Concurrencia: la base no admite dos sesiones abiertas del mismo curso (restricción única de
 * {@code V7}). Si un doble clic hace que dos peticiones inserten a la vez, la segunda pierde y
 * responde con la sesión de la primera ({@code AlreadyOpen}). Sin bloqueos sobre tablas de otros módulos.<br>
 *
 * <h2>Entradas / salidas</h2>
 * <ul>
 *   <li>Entrada: courseId, instructorEmail.</li>
 *   <li>Salida: {@code StartSessionResult}.</li>
 * </ul>
 *
 * <h2>Depende de</h2>
 * <ul>
 *   <li>{@code enrollment.api.CheckInstructorUseCase}</li>
 *   <li>{@code SessionRepository}, {@code SecretGenerator} (port.out)</li>
 *   <li>{@code SessionPolicy}, {@code java.time.Clock}</li>
 * </ul>
 */
// Sin @Transactional a propósito: un choque con la restricción única marcaría toda la transacción para
// rollback y no se podría volver a leer la sesión ganadora. Cada operación del repositorio es atómica.
@Service
public class StartSessionService implements StartSessionUseCase {

    private static final Logger LOG = LoggerFactory.getLogger(StartSessionService.class);

    private final CheckInstructorUseCase checkInstructor;
    private final SessionRepository sessionRepository;
    private final SecretGenerator secretGenerator;
    private final SessionPolicy sessionPolicy;
    private final Clock clock;

    public StartSessionService(CheckInstructorUseCase checkInstructor, SessionRepository sessionRepository,
            SecretGenerator secretGenerator, SessionPolicy sessionPolicy, Clock clock) {
        this.checkInstructor = checkInstructor;
        this.sessionRepository = sessionRepository;
        this.secretGenerator = secretGenerator;
        this.sessionPolicy = sessionPolicy;
        this.clock = clock;
    }

    @Override
    public StartSessionResult start(long courseId, String instructorEmail) {
        // SECURITY: solo el instructor del curso puede abrirle sesiones.
        if (!checkInstructor.teaches(instructorEmail, courseId)) {
            LOG.warn("Apertura de sesión rechazada: el curso {} no es del instructor que lo pidió", courseId);
            return new StartSessionResult.NotCourseOwner();
        }
        return openSessionId(courseId)
                .<StartSessionResult>map(StartSessionResult.AlreadyOpen::new)
                .orElseGet(() -> open(courseId, instructorEmail));
    }

    private Optional<Long> openSessionId(long courseId) {
        return sessionRepository.findOpenByCourse(courseId)
                .flatMap(this::closeIfExpired)
                .flatMap(ClassSession::id);
    }

    private StartSessionResult open(long courseId, String instructorEmail) {
        final ClassSession session =
                ClassSession.open(courseId, instructorEmail, secretGenerator.newSecret(), clock.instant());
        final Optional<Long> sessionId = sessionRepository.saveNewOpen(session).flatMap(ClassSession::id);
        if (sessionId.isPresent()) {
            LOG.info("Sesión {} abierta para el curso {}", sessionId.get(), courseId);
            return new StartSessionResult.Started(sessionId.get());
        }
        // Otra petición abrió la sesión entre la búsqueda y la inserción: se usa la suya.
        return new StartSessionResult.AlreadyOpen(openSessionId(courseId).orElseThrow(() ->
                new IllegalStateException("El curso " + courseId + " tenía una sesión abierta que ya no está")));
    }

    // Una sesión olvidada que ya venció se guarda como cerrada (en el instante en que venció) para
    // que no se reabra y libere el curso; vacío = hay que abrir una nueva.
    private Optional<ClassSession> closeIfExpired(ClassSession session) {
        if (sessionPolicy.isOpen(session, clock.instant())) {
            return Optional.of(session);
        }
        sessionRepository.save(sessionPolicy.close(session, clock.instant()));
        return Optional.empty();
    }
}
