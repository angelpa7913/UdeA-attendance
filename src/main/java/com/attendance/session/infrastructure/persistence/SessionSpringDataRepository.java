package com.attendance.session.infrastructure.persistence;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * <h2>Propósito</h2>
 * Repositorio Spring Data de {@code SessionJpaEntity}.
 *
 * <h2>Responsabilidad SOLID</h2>
 * S: acceso a la tabla; solo lo usa el adaptador.<br>
 *
 * <h2>Entradas / salidas</h2>
 * <ul>
 *   <li>{@code Optional<SessionJpaEntity> findFirstByCourseIdAndClosedAtIsNull(long courseId)}.</li>
 * </ul>
 *
 * <h2>Depende de</h2>
 * <ul>
 *   <li>{@code SessionJpaEntity}</li>
 * </ul>
 */
public interface SessionSpringDataRepository extends JpaRepository<SessionJpaEntity, Long> {

    Optional<SessionJpaEntity> findFirstByCourseIdAndClosedAtIsNull(long courseId);

    // Bloqueo de fila (SELECT ... FOR UPDATE, soportado por PostgreSQL y H2) sobre el curso: no lee sus
    // datos, solo lo usa como candado. Bloquear la búsqueda de sesiones abiertas no serviría: cuando no
    // hay ninguna (el caso del doble clic) no hay fila que bloquear.
    @Query(value = "SELECT id FROM courses WHERE id = :courseId FOR UPDATE", nativeQuery = true)
    Optional<Long> lockCourse(@Param("courseId") long courseId);
}
