package com.attendance.reporting.application;

import java.util.Optional;

import org.springframework.stereotype.Service;

import com.attendance.reporting.api.DescribeReportUseCase;
import com.attendance.reporting.api.ReportSession;
import com.attendance.reporting.application.port.out.ReportDataSource;

@Service
public class DescribeReportService implements DescribeReportUseCase {

    private final ReportDataSource reportDataSource;

    public DescribeReportService(ReportDataSource reportDataSource) {
        this.reportDataSource = reportDataSource;
    }

    @Override
    public Optional<ReportSession> describe(long sessionId, String instructorEmail) {
        return reportDataSource.sessionFor(sessionId, instructorEmail);
    }
}
