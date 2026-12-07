package com.attendance.reporting.application.port.out;

import java.time.Instant;

public record ReportRow(String courseCode, String courseGroup, String courseName, long sessionId,
        Instant sessionOpenedAt, String participantEmail, String participantName, String externalId,
        Instant registeredAt) {

    public boolean attended() {
        return registeredAt != null;
    }
}
