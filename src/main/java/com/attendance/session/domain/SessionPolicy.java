package com.attendance.session.domain;

import java.time.Duration;
import java.time.Instant;

/**
 * <h2>Propósito</h2>
 * Regla de vencimiento de una sesión de asistencia: se considera cerrada pasado {@code maxDuration}
 * desde que se abrió, aunque el instructor olvide cerrarla.
 *
 * <h2>Responsabilidad SOLID</h2>
 * S: la regla vive en un solo lugar; los servicios ya no leen la duración de la configuración.<br>
 * O: si la regla cambia (p. ej., vencer al terminar el horario del curso), solo cambia esta clase.
 *
 * <h2>Entradas / salidas</h2>
 * <ul>
 *   <li>Entrada: {@code Duration maxDuration} (positiva), una {@code ClassSession} y el instante actual.</li>
 *   <li>Salida: si acepta registros; la sesión cerrada (en el instante del vencimiento si ya venció).</li>
 * </ul>
 */
public record SessionPolicy(Duration maxDuration) {

    public SessionPolicy {
        if (maxDuration == null || maxDuration.isNegative() || maxDuration.isZero()) {
            throw new IllegalArgumentException("La duración máxima de la sesión debe ser positiva");
        }
    }

    public boolean isOpen(ClassSession session, Instant now) {
        return session.isOpenAt(now, maxDuration);
    }

    public ClassSession close(ClassSession session, Instant now) {
        return session.close(now, maxDuration);
    }
}
