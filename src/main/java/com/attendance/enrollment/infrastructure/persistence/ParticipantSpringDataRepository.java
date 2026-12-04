package com.attendance.enrollment.infrastructure.persistence;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

/**
 * <h2>Propósito</h2>
 * Repositorio Spring Data de {@code ParticipantJpaEntity}.
 *
 * <h2>Responsabilidad SOLID</h2>
 * S: acceso a una tabla. Solo lo usa {@code EnrollmentPersistenceAdapter} (nunca un servicio ni un controlador).<br>
 *
 * <h2>Entradas / salidas</h2>
 * <ul>
 *   <li>Métodos: {@code findByEmailIn} (importación por lotes).</li>
 * </ul>
 *
 * <h2>Depende de</h2>
 * <ul>
 *   <li>{@code ParticipantJpaEntity}</li>
 * </ul>
 */
public interface ParticipantSpringDataRepository extends JpaRepository<ParticipantJpaEntity, Long> {

    List<ParticipantJpaEntity> findByEmailIn(Collection<String> emails);
}
