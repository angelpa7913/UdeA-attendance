package com.attendance.session.api;

public interface CloseSessionUseCase {

    boolean close(long sessionId, String instructorEmail);
}
