package com.attendance.enrollment.infrastructure.persistence;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

/**
 * <h2>Propósito</h2>
 * Repositorio Spring Data de {@code CourseJpaEntity}.
 *
 * <h2>Responsabilidad SOLID</h2>
 * S: acceso a una tabla. Solo lo usa {@code EnrollmentPersistenceAdapter} (nunca un servicio ni un controlador).<br>
 *
 * <h2>Entradas / salidas</h2>
 * <ul>
 *   <li>Métodos: {@code findByInstructorEmail}, {@code existsByInstructorEmail} (para el rol, sin cargar cursos)
 *       y {@code findByCodeIn} (importación por lotes).</li>
 * </ul>
 *
 * <h2>Depende de</h2>
 * <ul>
 *   <li>{@code CourseJpaEntity}</li>
 * </ul>
 */
public interface CourseSpringDataRepository extends JpaRepository<CourseJpaEntity, Long> {

    List<CourseJpaEntity> findByInstructorEmail(String email);

    boolean existsByInstructorEmail(String email);

    boolean existsByIdAndInstructorEmail(long id, String email);

    List<CourseJpaEntity> findByCodeIn(Collection<String> codes);
}
