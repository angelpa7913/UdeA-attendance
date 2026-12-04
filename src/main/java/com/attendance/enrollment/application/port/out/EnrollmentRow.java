package com.attendance.enrollment.application.port.out;

/**
 * <h2>Propósito</h2>
 * Fila neutral leída de una fuente: independiente del formato de origen.
 *
 * <h2>Responsabilidad SOLID</h2>
 * S: solo datos de transporte entre la fuente y el servicio.<br>
 *
 * <h2>Entradas / salidas</h2>
 * <ul>
 *   <li>Componentes: {@code String participantEmail}, {@code String participantName}, {@code String externalId}, {@code String courseCode}, {@code String courseGroup}, {@code String courseName}.</li>
 * </ul>
 *
 * <h2>Depende de</h2>
 * <ul>
 *   <li>Nada.</li>
 * </ul>
 */
public record EnrollmentRow(String participantEmail, String participantName, String externalId,
        String courseCode, String courseGroup, String courseName) {
}
