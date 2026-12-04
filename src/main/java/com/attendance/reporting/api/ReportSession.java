package com.attendance.reporting.api;

import java.time.Instant;

/**
 * <h2>Propósito</h2>
 * DTO inmutable con la cabecera de una sesión para el reporte: curso y fecha de apertura.
 *
 * <h2>Responsabilidad SOLID</h2>
 * S: solo datos. Existe aunque nadie haya registrado asistencia, así "sesión sin asistentes" se
 * distingue de "sesión ajena o inexistente".
 */
public record ReportSession(long sessionId, String courseCode, String courseGroup, String courseName,
        Instant openedAt) {
}
