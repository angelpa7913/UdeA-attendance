package com.attendance.session.infrastructure.persistence;

import com.attendance.session.domain.ClassSession;

/**
 * <h2>Propósito</h2>
 * Convierte {@code ClassSession} ↔ {@code SessionJpaEntity}.
 *
 * <h2>Responsabilidad SOLID</h2>
 * S: solo conversión.<br>
 *
 * <h2>Entradas / salidas</h2>
 * <ul>
 *   <li>{@code toDomain(SessionJpaEntity)}, {@code toJpa(ClassSession)}.</li>
 * </ul>
 *
 * <h2>Depende de</h2>
 * <ul>
 *   <li>{@code ClassSession}, {@code SessionJpaEntity}</li>
 * </ul>
 */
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
