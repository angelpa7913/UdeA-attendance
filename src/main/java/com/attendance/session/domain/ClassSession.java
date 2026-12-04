package com.attendance.session.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import com.attendance.shared.domain.EmailAddress;

/**
 * <h2>Propósito</h2>
 * Entidad de dominio: una sesión de asistencia de un curso, con su ciclo de vida.
 *
 * <h2>Responsabilidad SOLID</h2>
 * S: reglas puras de abrir/cerrar. Sin Spring ni JPA. La hora llega como parámetro ({@code Instant}), nunca la lee sola.<br>
 *
 * <h2>Entradas / salidas</h2>
 * <ul>
 *   <li>Atributos: {@code Long id}, {@code long courseId}, {@code String instructorEmail}, {@code String secret}, {@code Instant openedAt}, {@code Instant closedAt} (nulo mientras está abierta; se expone como {@code Optional}).</li>
 *   <li>Métodos: {@code static ClassSession open(courseId, instructorEmail, secret, Instant now)}, {@code static ClassSession restore(...)} (desde la base), {@code ClassSession close(Instant now[, Duration maxDuration])}, {@code boolean isOpen()}, {@code boolean isOpenAt(Instant, Duration)}, {@code boolean isOwnedBy(String email)}.</li>
 *   <li>Invariantes: {@code courseId > 0}, correo del instructor válido, secreto no vacío y hora de apertura obligatoria.</li>
 * </ul>
 *
 * <h2>Depende de</h2>
 * <ul>
 *   <li>{@code java.time} y {@code EmailAddress} (shared.domain).</li>
 * </ul>
 */
public final class ClassSession {

    private final Long id;
    private final long courseId;
    private final String instructorEmail;
    private final String secret;
    private final Instant openedAt;
    private final Instant closedAt;

    private ClassSession(Long id, long courseId, String instructorEmail, String secret, Instant openedAt,
            Instant closedAt) {
        if (courseId <= 0) {
            throw new IllegalArgumentException("El id del curso debe ser positivo");
        }
        if (secret == null || secret.isBlank()) {
            throw new IllegalArgumentException("El secreto de la sesión es obligatorio");
        }
        if (openedAt == null) {
            throw new IllegalArgumentException("La hora de apertura es obligatoria");
        }
        this.id = id;
        this.courseId = courseId;
        this.instructorEmail = new EmailAddress(instructorEmail).value();
        this.secret = secret;
        this.openedAt = openedAt;
        this.closedAt = closedAt;
    }

    public static ClassSession open(long courseId, String instructorEmail, String secret, Instant now) {
        return new ClassSession(null, courseId, instructorEmail, secret, now, null);
    }

    /** Reconstruye una sesión guardada. {@code closedAt} es {@code null} si sigue abierta. */
    public static ClassSession restore(long id, long courseId, String instructorEmail, String secret,
            Instant openedAt, Instant closedAt) {
        return new ClassSession(id, courseId, instructorEmail, secret, openedAt, closedAt);
    }

    /** Cerrar una sesión ya cerrada la devuelve igual (idempotente). */
    public ClassSession close(Instant now) {
        return isOpen() ? new ClassSession(id, courseId, instructorEmail, secret, openedAt, now) : this;
    }

    /**
     * Cierra respetando la duración máxima: si la sesión ya había vencido, queda cerrada en el instante
     * en que venció y no en {@code now}, para que el reporte refleje cuándo dejó de aceptar registros.
     */
    public ClassSession close(Instant now, Duration maxDuration) {
        final Instant expiresAt = expiresAt(maxDuration);
        return close(now.isAfter(expiresAt) ? expiresAt : now);
    }

    /** Estado guardado: nadie la ha cerrado. No tiene en cuenta el vencimiento; para eso, {@link #isOpenAt}. */
    public boolean isOpen() {
        return closedAt == null;
    }

    /**
     * ¿Acepta registros en {@code now}? No está cerrada y no ha pasado {@code maxDuration} desde que se
     * abrió. Así una sesión olvidada se cierra sola, sin hilos ni tareas programadas.
     */
    public boolean isOpenAt(Instant now, Duration maxDuration) {
        return isOpen() && now.isBefore(expiresAt(maxDuration));
    }

    public Instant expiresAt(Duration maxDuration) {
        return openedAt.plus(maxDuration);
    }

    public boolean isOwnedBy(String email) {
        return instructorEmail.equalsIgnoreCase(email);
    }

    public Optional<Long> id() {
        return Optional.ofNullable(id);
    }

    public long courseId() {
        return courseId;
    }

    public String instructorEmail() {
        return instructorEmail;
    }

    public String secret() {
        return secret;
    }

    public Instant openedAt() {
        return openedAt;
    }

    public Optional<Instant> closedAt() {
        return Optional.ofNullable(closedAt);
    }
}
