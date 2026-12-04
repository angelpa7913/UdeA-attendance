package com.attendance.session.application;

import java.time.Clock;
import java.time.Duration;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.attendance.enrollment.api.ListInstructorCoursesUseCase;
import com.attendance.session.api.StartSessionResult;
import com.attendance.session.api.StartSessionUseCase;
import com.attendance.session.application.port.out.SecretGenerator;
import com.attendance.session.application.port.out.SessionRepository;
import com.attendance.session.domain.ClassSession;
import com.attendance.shared.config.AttendanceProperties;

/**
 * <h2>Propósito</h2>
 * Implementa {@code StartSessionUseCase}: verifica que el instructor sea dueño del curso y abre la sesión.
 *
 * <h2>Responsabilidad SOLID</h2>
 * S: un caso de uso. D: puertos por constructor.<br>
 * Concurrencia: corre en una transacción que bloquea el curso ({@code SessionRepository.lockCourse}),
 * así un doble clic en "Iniciar sesión de asistencia" no abre dos sesiones.<br>
 *
 * <h2>Entradas / salidas</h2>
 * <ul>
 *   <li>Entrada: courseId, instructorEmail.</li>
 *   <li>Salida: {@code StartSessionResult}.</li>
 * </ul>
 *
 * <h2>Depende de</h2>
 * <ul>
 *   <li>{@code enrollment.api.ListInstructorCoursesUseCase}</li>
 *   <li>{@code SessionRepository}, {@code SecretGenerator} (port.out)</li>
 *   <li>{@code java.time.Clock}</li>
 * </ul>
 */
@Service
public class StartSessionService implements StartSessionUseCase {

    private static final Logger LOG = LoggerFactory.getLogger(StartSessionService.class);

    private final ListInstructorCoursesUseCase listInstructorCourses;
    private final SessionRepository sessionRepository;
    private final SecretGenerator secretGenerator;
    private final AttendanceProperties properties;
    private final Clock clock;

    public StartSessionService(ListInstructorCoursesUseCase listInstructorCourses,
            SessionRepository sessionRepository, SecretGenerator secretGenerator,
            AttendanceProperties properties, Clock clock) {
        this.listInstructorCourses = listInstructorCourses;
        this.sessionRepository = sessionRepository;
        this.secretGenerator = secretGenerator;
        this.properties = properties;
        this.clock = clock;
    }

    @Override
    @Transactional
    public StartSessionResult start(long courseId, String instructorEmail) {
        // SECURITY: solo el instructor del curso puede abrirle sesiones.
        if (listInstructorCourses.coursesOf(instructorEmail).stream().noneMatch(c -> c.id() == courseId)) {
            LOG.warn("Apertura de sesión rechazada: el curso {} no es del instructor que lo pidió", courseId);
            return new StartSessionResult.NotCourseOwner();
        }
        sessionRepository.lockCourse(courseId);
        return sessionRepository.findOpenByCourse(courseId)
                .flatMap(this::closeIfExpired)
                .flatMap(ClassSession::id)
                .<StartSessionResult>map(StartSessionResult.AlreadyOpen::new)
                .orElseGet(() -> open(courseId, instructorEmail));
    }

    private StartSessionResult open(long courseId, String instructorEmail) {
        final long sessionId = sessionRepository.save(
                ClassSession.open(courseId, instructorEmail, secretGenerator.newSecret(), clock.instant()))
                .id().orElseThrow();
        LOG.info("Sesión {} abierta para el curso {}", sessionId, courseId);
        return new StartSessionResult.Started(sessionId);
    }

    // Una sesión olvidada que ya venció se guarda como cerrada (en el instante en que venció) para
    // que no se reabra; vacío = hay que abrir una nueva.
    private Optional<ClassSession> closeIfExpired(ClassSession session) {
        final Duration maxDuration = properties.session().maxDuration();
        if (session.isOpenAt(clock.instant(), maxDuration)) {
            return Optional.of(session);
        }
        sessionRepository.save(session.close(clock.instant(), maxDuration));
        return Optional.empty();
    }
}
