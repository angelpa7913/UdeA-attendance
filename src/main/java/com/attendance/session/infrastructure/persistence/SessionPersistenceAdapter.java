package com.attendance.session.infrastructure.persistence;

import java.util.Locale;
import java.util.Optional;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

import com.attendance.session.application.port.out.SessionRepository;
import com.attendance.session.domain.ClassSession;

@Component
public class SessionPersistenceAdapter implements SessionRepository {

    private static final String ONE_OPEN_PER_COURSE = "uq_sessions_open_course";

    private final SessionSpringDataRepository sessions;

    public SessionPersistenceAdapter(SessionSpringDataRepository sessions) {
        this.sessions = sessions;
    }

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
