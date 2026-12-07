package com.attendance.reporting.application;

import java.text.Normalizer;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;

import com.attendance.reporting.api.GenerateReportUseCase;
import com.attendance.reporting.api.GeneratedReport;
import com.attendance.reporting.api.ReportFormat;
import com.attendance.reporting.application.port.out.ReportDataSource;
import com.attendance.reporting.application.port.out.ReportExporter;
import com.attendance.shared.domain.Institution;

@Service
public class GenerateReportService implements GenerateReportUseCase {

    private static final String DIACRITICS = "\\p{M}";
    private static final String UNSAFE_FILE_NAME_CHARS = "[^A-Za-z0-9_-]+";
    private static final String FILE_NAME_SEPARATOR = "-";

    private final List<ReportExporter> exporters;
    private final ReportDataSource reportDataSource;
    private final Institution institution;
    private final Clock clock;

    public GenerateReportService(List<ReportExporter> exporters, ReportDataSource reportDataSource,
            Institution institution, Clock clock) {
        this.exporters = List.copyOf(exporters);
        this.reportDataSource = reportDataSource;
        this.institution = institution;
        this.clock = clock;
    }

    @Override
    public Optional<GeneratedReport> generate(long sessionId, ReportFormat format, String instructorEmail) {
        return exporters.stream()
                .filter(exporter -> exporter.supports(format))
                .findFirst()
                .flatMap(exporter -> export(exporter, sessionId, format, instructorEmail));
    }

    private Optional<GeneratedReport> export(ReportExporter exporter, long sessionId, ReportFormat format,
            String instructorEmail) {
        return reportDataSource.sessionFor(sessionId, instructorEmail)
                .map(session -> new GeneratedReport(fileName(sessionId, format), format.contentType(),
                        exporter.export(reportDataSource.rowsFor(sessionId, instructorEmail))));
    }

    private String fileName(long sessionId, ReportFormat format) {
        return safe(institution.name()) + FILE_NAME_SEPARATOR + sessionId + FILE_NAME_SEPARATOR
                + LocalDate.now(clock.withZone(institution.timeZone())) + "." + format.extension();
    }

    private static String safe(String value) {
        return Normalizer.normalize(value, Normalizer.Form.NFD)
                .replaceAll(DIACRITICS, "")
                .replaceAll(UNSAFE_FILE_NAME_CHARS, FILE_NAME_SEPARATOR);
    }
}
