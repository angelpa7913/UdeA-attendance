package com.attendance.reporting.api;

import java.util.Optional;

public interface GenerateReportUseCase {

    Optional<GeneratedReport> generate(long sessionId, ReportFormat format, String instructorEmail);
}
