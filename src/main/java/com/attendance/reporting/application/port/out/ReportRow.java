package com.attendance.reporting.application.port.out;

import java.time.Instant;

/**
 * <h2>Propósito</h2>
 * Fila neutral del reporte, independiente del formato de salida.
 *
 * <h2>Responsabilidad SOLID</h2>
 * S: solo datos.<br>
 *
 * <h2>Entradas / salidas</h2>
 * <ul>
 *   <li>Componentes: {@code String courseCode}, {@code String courseGroup}, {@code long sessionId}, {@code Instant sessionOpenedAt}, {@code String participantEmail}, {@code String participantName}, {@code String externalId}, {@code Instant registeredAt} ({@code null} si el inscrito no asistió).</li>
 *   <li>{@code boolean attended()}: si registró asistencia.</li>
 * </ul>
 *
 * <h2>Depende de</h2>
 * <ul>
 *   <li>Nada.</li>
 * </ul>
 */
public record ReportRow(String courseCode, String courseGroup, String courseName, long sessionId,
        Instant sessionOpenedAt, String participantEmail, String participantName, String externalId,
        Instant registeredAt) {

    public boolean attended() {
        return registeredAt != null;
    }
}
