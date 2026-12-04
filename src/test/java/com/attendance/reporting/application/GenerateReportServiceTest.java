package com.attendance.reporting.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.attendance.reporting.api.GeneratedReport;
import com.attendance.reporting.api.ReportFormat;
import com.attendance.reporting.api.ReportSession;
import com.attendance.reporting.application.port.out.ReportDataSource;
import com.attendance.reporting.application.port.out.ReportExporter;
import com.attendance.reporting.application.port.out.ReportRow;
import com.attendance.shared.config.AttendanceProperties;

/**
 * <h2>Propósito</h2>
 * Escenarios de {@code GenerateReportService}.
 *
 * <h2>Responsabilidad SOLID</h2>
 * Prueba unitaria: se ejecuta sin levantar Spring (Mockito o adaptadores en memoria).<br>
 *
 * <h2>Entradas / salidas</h2>
 * <ul>
 *   <li>Entrada: escenarios descritos en cada método.</li>
 *   <li>Salida: aserciones sobre el resultado.</li>
 * </ul>
 *
 * <h2>Depende de</h2>
 * <ul>
 *   <li>{@code GenerateReportService}</li>
 *   <li>Fakes de {@code ReportExporter} y {@code ReportDataSource}</li>
 *   <li>{@code Clock.fixed}</li>
 * </ul>
 */
class GenerateReportServiceTest {

    private static final Instant NOW = Instant.parse("2026-03-04T12:00:00Z");
    private static final String OWNER = "instructor@x.com";
    private static final long SESSION_ID = 1L;
    private static final ReportSession SESSION = new ReportSession(SESSION_ID, "C1", "01", "Curso", NOW);
    private static final ReportRow ROW =
            new ReportRow("C1", "01", "Curso", SESSION_ID, NOW, "ana@x.com", "Ana", null, NOW);

    @Test
    void usesExporterThatSupportsFormat() {
        final GenerateReportService service =
                service(List.of(ROW), List.of(exporter(false, "otro"), exporter(true, "correcto")));
        assertThat(service.generate(SESSION_ID, ReportFormat.CSV, OWNER))
                .map(report -> new String(report.content(), StandardCharsets.UTF_8))
                .contains("correcto");
    }

    @Test
    void returnsEmptyWhenNoExporterSupportsFormat() {
        assertThat(service(List.of(ROW), List.of(exporter(false, "otro"))).generate(SESSION_ID, ReportFormat.CSV, OWNER))
                .isEmpty();
    }

    @Test
    void returnsEmptyWhenSessionNotOwned() {
        assertThat(service(List.of(ROW), List.of(exporter(true, "x"))).generate(SESSION_ID, ReportFormat.CSV, "otro@x.com"))
                .isEmpty();
    }

    @Test
    void generatesReportForOwnSessionWithoutAttendees() {
        // "Nadie asistió" es un dato válido: no debe confundirse con una sesión ajena (404).
        assertThat(service(List.of(), List.of(exporter(true, "solo encabezados")))
                .generate(SESSION_ID, ReportFormat.CSV, OWNER)).isPresent();
    }

    @Test
    void buildsFileNameWithDateFromClock() {
        final Optional<GeneratedReport> report =
                service(List.of(ROW), List.of(exporter(true, "x"))).generate(SESSION_ID, ReportFormat.CSV, OWNER);
        assertThat(report).map(GeneratedReport::fileName).contains("Institucion-de-prueba-1-2026-03-04.csv");
    }

    @Test
    void fileNameUsesInstitutionDateNotUtcDate() {
        // 02:00 UTC del 4 de diciembre son las 21:00 del 3 de diciembre en Bogotá.
        final GenerateReportService service = service(List.of(ROW), List.of(exporter(true, "x")),
                Instant.parse("2026-12-04T02:00:00Z"), ZoneId.of("America/Bogota"));
        assertThat(service.generate(SESSION_ID, ReportFormat.CSV, OWNER)).map(GeneratedReport::fileName)
                .contains("Institucion-de-prueba-1-2026-12-03.csv");
    }

    private static GenerateReportService service(List<ReportRow> rows, List<ReportExporter> exporters) {
        return service(rows, exporters, NOW, ZoneOffset.UTC);
    }

    private static GenerateReportService service(List<ReportRow> rows, List<ReportExporter> exporters, Instant now,
            ZoneId timeZone) {
        final AttendanceProperties properties = new AttendanceProperties("Institución de prueba", List.of("x.com"),
                new AttendanceProperties.Qr(20, 1, 120, 480), List.of(),
                new AttendanceProperties.Session(240), timeZone);
        return new GenerateReportService(exporters, new OwnedSessionDataSource(rows), properties,
                Clock.fixed(now, ZoneOffset.UTC));
    }

    private static ReportExporter exporter(boolean supported, String content) {
        return new ReportExporter() {
            @Override
            public boolean supports(ReportFormat format) {
                return supported;
            }

            @Override
            public byte[] export(List<ReportRow> rows) {
                return content.getBytes(StandardCharsets.UTF_8);
            }
        };
    }

    /** La sesión SESSION_ID pertenece a OWNER; para cualquier otro correo no existe. */
    private record OwnedSessionDataSource(List<ReportRow> rows) implements ReportDataSource {

        @Override
        public Optional<ReportSession> sessionFor(long sessionId, String instructorEmail) {
            return sessionId == SESSION_ID && OWNER.equals(instructorEmail) ? Optional.of(SESSION) : Optional.empty();
        }

        @Override
        public List<ReportRow> rowsFor(long sessionId, String instructorEmail) {
            return sessionFor(sessionId, instructorEmail).isPresent() ? rows : List.of();
        }
    }
}
