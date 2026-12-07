package com.attendance.attendance.application;

import org.springframework.stereotype.Service;

import com.attendance.attendance.api.CountAttendeesUseCase;
import com.attendance.attendance.application.port.out.AttendanceRepository;

@Service
public class CountAttendeesService implements CountAttendeesUseCase {

    private final AttendanceRepository attendanceRepository;

    public CountAttendeesService(AttendanceRepository attendanceRepository) {
        this.attendanceRepository = attendanceRepository;
    }

    @Override
    public long countBySession(long sessionId) {
        return attendanceRepository.countBySession(sessionId);
    }
}
