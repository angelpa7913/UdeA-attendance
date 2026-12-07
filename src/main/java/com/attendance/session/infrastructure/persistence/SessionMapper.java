package com.attendance.session.infrastructure.persistence;

import com.attendance.session.domain.ClassSession;

public final class SessionMapper {

    private SessionMapper() {
    }

    static ClassSession toDomain(SessionJpaEntity entity) {
        return ClassSession.restore(entity.getId(), entity.getCourseId(), entity.getInstructorEmail(),
                entity.getSecret(), entity.getOpenedAt(), entity.getClosedAt());
    }

    static SessionJpaEntity toJpa(ClassSession session) {
        return new SessionJpaEntity(session.id().orElse(null), session.courseId(), session.instructorEmail(),
                session.secret(), session.openedAt(), session.closedAt().orElse(null));
    }
}
