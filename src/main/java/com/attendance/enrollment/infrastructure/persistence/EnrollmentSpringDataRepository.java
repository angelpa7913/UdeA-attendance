package com.attendance.enrollment.infrastructure.persistence;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EnrollmentSpringDataRepository
        extends JpaRepository<EnrollmentJpaEntity, EnrollmentJpaEntity.Key> {

    @Query("""
            select e.participantId
            from EnrollmentJpaEntity e, ParticipantJpaEntity p
            where p.id = e.participantId and p.email = :email and e.courseId = :courseId
            """)
    Optional<Long> findParticipantIdEnrolled(@Param("email") String email, @Param("courseId") long courseId);

    List<EnrollmentJpaEntity> findByCourseIdIn(Collection<Long> courseIds);
}
