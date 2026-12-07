package com.attendance.attendance.api;

public interface CountAttendeesUseCase {

    long countBySession(long sessionId);
}
