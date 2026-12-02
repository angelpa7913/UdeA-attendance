package com.attendance.session.application;

import java.time.Clock;
import java.time.Duration;
import java.util.Optional;

import org.springframework.stereotype.Service;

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
 *
 * <h2>Entradas / salidas</h2>
 * <ul>
 *   <li>Entrada: courseId, instructorEmail.</li>
 *   <li>Salida: {@code StartSessionResult}.</li>
 * </ul>
 *
 * <h2>Pasos a implementar</h2>
 * <ol>
 *   <li>{@code @Service}. Constructor con {@code ListInstructorCoursesUseCase}, {@code SessionRepository}, {@code SecretGenerator}, {@code Clock}.</li>
 *   <li>// SECURITY: si el curso no está en {@code coursesOf(instructorEmail)} → {@code NotCourseOwner} (retorno temprano).</li>
 *   <li>Si ya hay una sesión abierta del curso → {@code AlreadyOpen(id)} (decide si reutilizarla).</li>
 *   <li>Crear {@code ClassSession.open(..., secretGenerator.newSecret(), clock.instant())}, guardar y devolver {@code Started(id)}.</li>
 * </ol>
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
    public StartSessionResult start(long courseId, String instructorEmail) {
        // SECURITY: solo el instructor del curso puede abrirle sesiones.
        if (listInstructorCourses.coursesOf(instructorEmail).stream().noneMatch(c -> c.id() == courseId)) {
            return new StartSessionResult.NotCourseOwner();
        }
        final Optional<ClassSession> open = sessionRepository.findOpenByCourse(courseId).flatMap(this::closeIfExpired);
        if (open.isPresent()) {
            return new StartSessionResult.AlreadyOpen(open.get().id().orElseThrow());
        }
        final ClassSession session = sessionRepository.save(
                ClassSession.open(courseId, instructorEmail, secretGenerator.newSecret(), clock.instant()));
        return new StartSessionResult.Started(session.id().orElseThrow());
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
