package com.attendance.attendance.application.port.out;

import com.attendance.attendance.domain.AttendanceRecord;

public interface AttendanceRepository {

    boolean exists(long sessionId, long participantId);

    boolean save(AttendanceRecord attendanceRecord);

    long countBySession(long sessionId);
}
