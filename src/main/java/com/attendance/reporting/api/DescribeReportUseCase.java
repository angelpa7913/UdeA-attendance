package com.attendance.reporting.api;

import java.util.Optional;

/**
 * <h2>Propósito</h2>
 * Puerto de entrada: datos de la sesión para la página del reporte.
 *
 * <h2>Entradas / salidas</h2>
 * <ul>
 *   <li>Entrada: {@code long sessionId}, {@code String instructorEmail}.</li>
 *   <li>Salida: {@code Optional<ReportSession>}; vacío si la sesión no existe o es de otro instructor.</li>
 * </ul>
 */
public interface DescribeReportUseCase {

    Optional<ReportSession> describe(long sessionId, String instructorEmail);
}
