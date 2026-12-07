package com.attendance.session.infrastructure.persistence;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface SessionSpringDataRepository extends JpaRepository<SessionJpaEntity, Long> {

    Optional<SessionJpaEntity> findFirstByCourseIdAndClosedAtIsNull(long courseId);
}
