package com.attendance.reporting.api;

import java.time.Instant;

public record ReportSession(long sessionId, String courseCode, String courseGroup, String courseName,
        Instant openedAt) {
}
