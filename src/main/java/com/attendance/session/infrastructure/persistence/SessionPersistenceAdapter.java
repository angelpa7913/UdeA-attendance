package com.attendance.session.infrastructure.persistence;

import java.util.Locale;
import java.util.Optional;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

import com.attendance.session.application.port.out.SessionRepository;
import com.attendance.session.domain.ClassSession;

/**
 * <h2>Propósito</h2>
 * Implementa {@code SessionRepository} con Spring Data.
 *
 * <h2>Responsabilidad SOLID</h2>
 * D/L: adaptador intercambiable.<br>
 *
 * <h2>Entradas / salidas</h2>
 * <ul>
 *   <li>Las del puerto.</li>
 * </ul>
 *
 * <h2>Depende de</h2>
 * <ul>
 *   <li>{@code SessionRepository} (port.out)</li>
 *   <li>{@code SessionSpringDataRepository}, {@code SessionMapper}</li>
 * </ul>
 */
@Component
public class SessionPersistenceAdapter implements SessionRepository {

    // Nombre de la restricción en V7__sessions_one_open_per_course.sql.
    private static final String ONE_OPEN_PER_COURSE = "uq_sessions_open_course";

    private final SessionSpringDataRepository sessions;

    public SessionPersistenceAdapter(SessionSpringDataRepository sessions) {
        this.sessions = sessions;
    }

    // saveAndFlush: el UPDATE que cierra una sesión vencida debe llegar a la base antes del INSERT de la
    // nueva, o la restricción única de V7 los vería como dos sesiones abiertas del mismo curso.
    @Override
    public ClassSession save(ClassSession session) {
        return SessionMapper.toDomain(sessions.saveAndFlush(SessionMapper.toJpa(session)));
    }

    @Override
    public Optional<ClassSession> saveNewOpen(ClassSession session) {
        try {
            return Optional.of(save(session));
        } catch (DataIntegrityViolationException e) {
            if (!isOneOpenPerCourseViolation(e)) {
                throw e;
            }
            return Optional.empty();
        }
    }

    // Solo la restricción "una sesión abierta por curso" significa "ya estaba abierta"; cualquier otra
    // violación (p. ej., un curso que no existe) es un error y se propaga.
    private static boolean isOneOpenPerCourseViolation(DataIntegrityViolationException e) {
        final String message = e.getMostSpecificCause().getMessage();
        return message != null && message.toLowerCase(Locale.ROOT).contains(ONE_OPEN_PER_COURSE);
    }

    @Override
    public Optional<ClassSession> findById(long id) {
        return sessions.findById(id).map(SessionMapper::toDomain);
    }

    @Override
    public Optional<ClassSession> findOpenByCourse(long courseId) {
        return sessions.findFirstByCourseIdAndClosedAtIsNull(courseId).map(SessionMapper::toDomain);
    }

}
