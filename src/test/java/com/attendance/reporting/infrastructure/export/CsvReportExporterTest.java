package com.attendance.reporting.infrastructure.export;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.attendance.reporting.api.ReportFormat;
import com.attendance.reporting.application.port.out.ReportRow;
import com.attendance.shared.config.AttendanceProperties;

/**
 * <h2>Propósito</h2>
 * Escenarios de {@code CsvReportExporter}: protección contra fórmulas, escape y zona horaria.
 */
class CsvReportExporterTest {

    private static final Instant OPENED = Instant.parse("2026-12-02T14:00:00Z");
    private static final Instant REGISTERED = Instant.parse("2026-12-02T14:05:00.123456Z");
    private static final String HEADER = "course_code,course_group,course_name,session_id,session_opened_at,"
            + "participant_email,participant_name,external_id,attended,registered_at";

    private final CsvReportExporter exporter = new CsvReportExporter(new AttendanceProperties("Institución",
            List.of("x.com"), new AttendanceProperties.Qr(20, 1, 120, 480), List.of(),
            new AttendanceProperties.Session(240), ZoneId.of("America/Bogota")));

    @Test
    void writesTimesInConfiguredZoneWithOffsetAndWithoutFractions() {
        assertThat(lines(row("Ana", "A-1"))[1])
                .contains("2026-12-02T09:00:00-05:00")
                .endsWith(",sí,2026-12-02T09:05:00-05:00");
    }

    @Test
    void guardsValuesThatExcelWouldTreatAsFormulas() {
        assertThat(lines(row("=HYPERLINK(\"x\")", "+1"), row("-2", "@SUM(A1)"))).satisfies(lines -> {
            assertThat(lines[1]).contains("\"'=HYPERLINK(\"\"x\"\")\"", ",'+1,");
            assertThat(lines[2]).contains(",'-2,", ",'@SUM(A1),");
        });
    }

    @Test
    void quotesCommasQuotesAndLineBreaks() {
        assertThat(new String(exporter.export(List.of(row("Pérez, \"Ana\"\nB", ""))), StandardCharsets.UTF_8))
                .contains("\"Pérez, \"\"Ana\"\"\nB\"");
    }

    @Test
    void marksAbsenteesWithoutRegistrationTime() {
        final ReportRow absent = new ReportRow("MAT-101", "01", "Cálculo", 7L, OPENED, "bea@x.com", "Bea", "", null);
        assertThat(lines(absent)[1]).endsWith(",Bea,,no,");
    }

    @Test
    void writesOnlyHeaderWhenThereAreNoRows() {
        assertThat(new String(exporter.export(List.of()), StandardCharsets.UTF_8))
                .isEqualTo("﻿" + HEADER + "\r\n");
    }

    @Test
    void supportsCsv() {
        assertThat(exporter.supports(ReportFormat.CSV)).isTrue();
    }

    private String[] lines(ReportRow... rows) {
        return new String(exporter.export(List.of(rows)), StandardCharsets.UTF_8).split("\r\n");
    }

    private static ReportRow row(String name, String externalId) {
        return new ReportRow("MAT-101", "01", "Cálculo", 7L, OPENED, "ana@x.com", name, externalId, REGISTERED);
    }
}
