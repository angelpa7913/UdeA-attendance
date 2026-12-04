package com.attendance.enrollment.infrastructure.persistence;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * <h2>Propósito</h2>
 * Repositorio Spring Data de {@code EnrollmentJpaEntity}.
 *
 * <h2>Responsabilidad SOLID</h2>
 * S: acceso a una tabla. Solo lo usa {@code EnrollmentPersistenceAdapter} (nunca un servicio ni un controlador).<br>
 *
 * <h2>Entradas / salidas</h2>
 * <ul>
 *   <li>Métodos: consulta con JOIN a participants por email y course_id.</li>
 * </ul>
 *
 * <h2>Depende de</h2>
 * <ul>
 *   <li>{@code EnrollmentJpaEntity}</li>
 * </ul>
 */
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
