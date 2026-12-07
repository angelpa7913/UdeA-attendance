package com.attendance.session.api;

public interface StartSessionUseCase {

    StartSessionResult start(long courseId, String instructorEmail);
}
