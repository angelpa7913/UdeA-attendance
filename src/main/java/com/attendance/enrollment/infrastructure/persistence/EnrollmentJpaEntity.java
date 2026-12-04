package com.attendance.enrollment.infrastructure.persistence;

import java.io.Serializable;
import java.util.Objects;

import org.springframework.data.domain.Persistable;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

/**
 * <h2>Propósito</h2>
 * Entidad JPA de la tabla {@code enrollments}.
 *
 * <h2>Responsabilidad SOLID</h2>
 * S: solo mapeo objeto-relacional. Distinta de la entidad de dominio; se unen con {@code EnrollmentMapper}.<br>
 *
 * <h2>Entradas / salidas</h2>
 * <ul>
 *   <li>Campos: PK compuesta ({@code participantId}, {@code courseId}) con {@code @IdClass}.</li>
 *   <li>Siempre es nueva ({@code isNew() = true}): el adaptador solo la guarda si no existía, y así
 *       Spring Data hace un INSERT directo en lugar de un SELECT + INSERT por fila.</li>
 * </ul>
 *
 * <h2>Depende de</h2>
 * <ul>
 *   <li>Jakarta Persistence. Nada de otros módulos.</li>
 * </ul>
 */
@Entity
@Table(name = "enrollments")
@IdClass(EnrollmentJpaEntity.Key.class)
public class EnrollmentJpaEntity implements Persistable<EnrollmentJpaEntity.Key> {

    @Id
    @Column(name = "participant_id")
    private Long participantId;

    @Id
    @Column(name = "course_id")
    private Long courseId;

    protected EnrollmentJpaEntity() {
    }

    public EnrollmentJpaEntity(Long participantId, Long courseId) {
        this.participantId = participantId;
        this.courseId = courseId;
    }

    public Long getParticipantId() {
        return participantId;
    }

    public Long getCourseId() {
        return courseId;
    }

    @Override
    public Key getId() {
        return new Key(participantId, courseId);
    }

    @Override
    public boolean isNew() {
        return true;
    }

    /** Clave primaria compuesta de la inscripción. */
    public static class Key implements Serializable {

        private static final long serialVersionUID = 1L;

        private Long participantId;
        private Long courseId;

        protected Key() {
        }

        public Key(Long participantId, Long courseId) {
            this.participantId = participantId;
            this.courseId = courseId;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Key key
                    && Objects.equals(participantId, key.participantId)
                    && Objects.equals(courseId, key.courseId);
        }

        @Override
        public int hashCode() {
            return Objects.hash(participantId, courseId);
        }
    }
}
