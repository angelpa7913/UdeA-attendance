package com.attendance.attendance.domain;

import java.time.Instant;

public record AttendanceRecord(long sessionId, long participantId, Instant registeredAt) {

    public AttendanceRecord {
        if (sessionId <= 0 || participantId <= 0) {
            throw new IllegalArgumentException("Los ids del registro deben ser positivos");
        }
        if (registeredAt == null) {
            throw new IllegalArgumentException("La hora del registro es obligatoria");
        }
    }
}
