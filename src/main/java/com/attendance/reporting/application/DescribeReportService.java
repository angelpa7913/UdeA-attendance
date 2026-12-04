package com.attendance.reporting.application;

import java.util.Optional;

import org.springframework.stereotype.Service;

import com.attendance.reporting.api.DescribeReportUseCase;
import com.attendance.reporting.api.ReportSession;
import com.attendance.reporting.application.port.out.ReportDataSource;

/**
 * <h2>Propósito</h2>
 * Implementa {@code DescribeReportUseCase}.
 *
 * <h2>Depende de</h2>
 * <ul>
 *   <li>{@code ReportDataSource} (port.out)</li>
 * </ul>
 */
@Service
public class DescribeReportService implements DescribeReportUseCase {

    private final ReportDataSource reportDataSource;

    public DescribeReportService(ReportDataSource reportDataSource) {
        this.reportDataSource = reportDataSource;
    }

    @Override
    public Optional<ReportSession> describe(long sessionId, String instructorEmail) {
        // SECURITY: la consulta filtra por instructor; una sesión ajena no devuelve nada.
        return reportDataSource.sessionFor(sessionId, instructorEmail);
    }
}
