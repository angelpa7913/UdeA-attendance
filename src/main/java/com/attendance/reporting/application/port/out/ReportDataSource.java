package com.attendance.reporting.application.port.out;

import java.util.List;
import java.util.Optional;

import com.attendance.reporting.api.ReportSession;

public interface ReportDataSource {

    Optional<ReportSession> sessionFor(long sessionId, String instructorEmail);

    List<ReportRow> rowsFor(long sessionId, String instructorEmail);
}
