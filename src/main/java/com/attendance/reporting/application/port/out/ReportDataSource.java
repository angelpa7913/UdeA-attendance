package com.attendance.reporting.application.port.out;

import java.util.List;
import java.util.Optional;

import com.attendance.reporting.api.ReportSession;

/**
 * <h2>Propósito</h2>
 * Puerto de salida: cabecera de la sesión (vista {@code report_sessions}) y filas de asistencia
 * (vista {@code attendance_report}).
 *
 * <h2>Responsabilidad SOLID</h2>
 * I/D: dos consultas; el servicio no sabe que es SQL.<br>
 *
 * <h2>Entradas / salidas</h2>
 * <ul>
 *   <li>{@code Optional<ReportSession> sessionFor(long sessionId, String instructorEmail)}: vacío si la sesión
 *       no existe o no es del instructor. Es la autorización del reporte.</li>
 *   <li>{@code List<ReportRow> rowsFor(long sessionId, String instructorEmail)}: una fila por inscrito del
 *       curso, asistiera o no (los ausentes con {@code registeredAt} nulo). Vacía si el curso no tiene
 *       inscritos o la sesión no es del instructor.</li>
 * </ul>
 *
 * <h2>Depende de</h2>
 * <ul>
 *   <li>{@code ReportRow}, {@code ReportSession} (api)</li>
 * </ul>
 */
public interface ReportDataSource {

    Optional<ReportSession> sessionFor(long sessionId, String instructorEmail);

    /** Todos los inscritos del curso de la sesión; los ausentes con {@code registeredAt} nulo. */
    List<ReportRow> rowsFor(long sessionId, String instructorEmail);
}
