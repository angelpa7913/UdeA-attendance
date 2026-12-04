package com.attendance.reporting.infrastructure.export;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.springframework.stereotype.Component;

import com.attendance.reporting.api.ReportFormat;
import com.attendance.reporting.application.port.out.ReportExporter;
import com.attendance.reporting.application.port.out.ReportRow;
import com.attendance.shared.config.AttendanceProperties;

/**
 * <h2>Propósito</h2>
 * Implementa {@code ReportExporter} para CSV.
 *
 * <h2>Responsabilidad SOLID</h2>
 * O: un formato = una clase. S: solo escribir CSV.<br>
 *
 * <h2>Entradas / salidas</h2>
 * <ul>
 *   <li>{@code supports(CSV)} → true.</li>
 *   <li>{@code export(rows)} → bytes UTF-8 con BOM (para que Excel reconozca los acentos). Sin filas,
 *       el archivo trae solo los encabezados.</li>
 *   <li>Una fila por inscrito: {@code attended} es {@code sí} o {@code no}; los ausentes no tienen
 *       {@code registered_at}.</li>
 *   <li>Las horas se escriben en ISO-8601 con desfase ({@code 2026-12-02T09:05:00-05:00}) en la zona
 *       {@code attendance.time-zone}.</li>
 * </ul>
 *
 * <h2>Depende de</h2>
 * <ul>
 *   <li>{@code ReportExporter}, {@code ReportRow} (port.out)</li>
 *   <li>{@code ReportFormat}</li>
 *   <li>{@code AttendanceProperties} (shared): zona horaria</li>
 * </ul>
 */
@Component
public class CsvReportExporter implements ReportExporter {

    private static final String SEPARATOR = ",";
    private static final String LINE_END = "\r\n";
    private static final String QUOTE = "\"";
    private static final String BYTE_ORDER_MARK = "\uFEFF";
    private static final String FORMULA_GUARD = "'";
    private static final String FORMULA_PREFIXES = "=+-@\t\r";
    private static final String ATTENDED = "sí";
    private static final String ABSENT = "no";
    private static final String CHARS_TO_QUOTE = ",\"\r\n";
    private static final String HEADER = String.join(SEPARATOR, "course_code", "course_group", "course_name",
            "session_id", "session_opened_at", "participant_email", "participant_name", "external_id",
            "attended", "registered_at");

    private final DateTimeFormatter dateTimeFormatter;

    public CsvReportExporter(AttendanceProperties properties) {
        this.dateTimeFormatter = DateTimeFormatter.ISO_OFFSET_DATE_TIME.withZone(properties.timeZone());
    }

    @Override
    public boolean supports(ReportFormat format) {
        return format == ReportFormat.CSV;
    }

    @Override
    public byte[] export(List<ReportRow> rows) {
        final String lines = Stream.concat(Stream.of(HEADER), rows.stream().map(this::toLine))
                .collect(Collectors.joining(LINE_END));
        return (BYTE_ORDER_MARK + lines + LINE_END).getBytes(StandardCharsets.UTF_8);
    }

    private String toLine(ReportRow row) {
        return Stream.of(row.courseCode(), row.courseGroup(), row.courseName(), row.sessionId(),
                        row.sessionOpenedAt(), row.participantEmail(), row.participantName(), row.externalId(),
                        row.attended() ? ATTENDED : ABSENT, row.registeredAt())
                .map(value -> escape(format(value)))
                .collect(Collectors.joining(SEPARATOR));
    }

    private String format(Object value) {
        if (value instanceof Instant instant) {
            return dateTimeFormatter.format(instant.truncatedTo(ChronoUnit.SECONDS));
        }
        return Objects.toString(value, "");
    }

    private static String escape(String value) {
        final String guarded = guardFormula(value);
        final boolean mustQuote = guarded.chars().anyMatch(c -> CHARS_TO_QUOTE.indexOf(c) >= 0);
        return mustQuote ? QUOTE + guarded.replace(QUOTE, QUOTE + QUOTE) + QUOTE : guarded;
    }

    // SECURITY: evita que Excel interprete como fórmula un valor escrito por un usuario.
    private static String guardFormula(String value) {
        final boolean isFormula = !value.isEmpty() && FORMULA_PREFIXES.indexOf(value.charAt(0)) >= 0;
        return isFormula ? FORMULA_GUARD + value : value;
    }
}
