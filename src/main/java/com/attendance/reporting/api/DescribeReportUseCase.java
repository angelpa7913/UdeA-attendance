package com.attendance.reporting.api;

import java.util.Optional;

public interface DescribeReportUseCase {

    Optional<ReportSession> describe(long sessionId, String instructorEmail);
}
