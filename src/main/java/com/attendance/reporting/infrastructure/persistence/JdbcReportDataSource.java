package com.attendance.reporting.infrastructure.persistence;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

import com.attendance.reporting.api.ReportSession;
import com.attendance.reporting.application.port.out.ReportDataSource;
import com.attendance.reporting.application.port.out.ReportRow;

/**
 * <h2>Propósito</h2>
 * Implementa {@code ReportDataSource} con SQL nativo ({@code JdbcClient}) sobre las vistas
 * {@code report_sessions} y {@code attendance_report}. No usa JPA: no hay entidades de reporte.
 *
 * <h2>Responsabilidad SOLID</h2>
 * D/L: adaptador intercambiable. Solo lectura.<br>
 *
 * <h2>Entradas / salidas</h2>
 * <ul>
 *   <li>Las del puerto.</li>
 * </ul>
 *
 * <h2>Depende de</h2>
 * <ul>
 *   <li>{@code ReportDataSource}, {@code ReportRow} (port.out), {@code ReportSession} (api)</li>
 * </ul>
 */
@Component
public class JdbcReportDataSource implements ReportDataSource {

    // SECURITY: parámetros enlazados; los valores nunca se concatenan en el SQL. Ambas consultas filtran
    // por instructor: una sesión ajena no devuelve nada.
    private static final String SESSION_SQL = """
            SELECT session_id, course_code, course_group, course_name, session_opened_at
            FROM report_sessions
            WHERE session_id = ? AND instructor_email = ?
            """;
    private static final String ROWS_SQL = """
            SELECT course_code, course_group, course_name, session_id, session_opened_at,
                   participant_email, participant_name, external_id, registered_at
            FROM attendance_report
            WHERE session_id = ? AND instructor_email = ?
            ORDER BY participant_name
            """;

    private final JdbcClient jdbcClient;

    public JdbcReportDataSource(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    @Override
    public Optional<ReportSession> sessionFor(long sessionId, String instructorEmail) {
        return jdbcClient.sql(SESSION_SQL).params(sessionId, instructorEmail)
                .query((resultSet, rowNumber) -> new ReportSession(resultSet.getLong("session_id"),
                        resultSet.getString("course_code"), resultSet.getString("course_group"),
                        resultSet.getString("course_name"), instant(resultSet, "session_opened_at")))
                .optional();
    }

    @Override
    public List<ReportRow> rowsFor(long sessionId, String instructorEmail) {
        return jdbcClient.sql(ROWS_SQL).params(sessionId, instructorEmail)
                .query((resultSet, rowNumber) -> toRow(resultSet))
                .list();
    }

    private static ReportRow toRow(ResultSet resultSet) throws SQLException {
        return new ReportRow(resultSet.getString("course_code"), resultSet.getString("course_group"),
                resultSet.getString("course_name"), resultSet.getLong("session_id"),
                instant(resultSet, "session_opened_at"), resultSet.getString("participant_email"),
                resultSet.getString("participant_name"), resultSet.getString("external_id"),
                instant(resultSet, "registered_at"));
    }

    private static Instant instant(ResultSet resultSet, String column) throws SQLException {
        final OffsetDateTime value = resultSet.getObject(column, OffsetDateTime.class);
        return value == null ? null : value.toInstant();
    }
}
