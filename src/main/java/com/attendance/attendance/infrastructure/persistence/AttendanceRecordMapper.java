package com.attendance.attendance.infrastructure.persistence;

import com.attendance.attendance.domain.AttendanceRecord;

public final class AttendanceRecordMapper {

    private AttendanceRecordMapper() {
    }

    static AttendanceRecordJpaEntity toJpa(AttendanceRecord attendanceRecord) {
        return new AttendanceRecordJpaEntity(attendanceRecord.sessionId(), attendanceRecord.participantId(),
                attendanceRecord.registeredAt());
    }
}
