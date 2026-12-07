package com.attendance.enrollment.api;

public interface CheckInstructorUseCase {

    boolean hasCourses(String instructorEmail);

    boolean teaches(String instructorEmail, long courseId);
}
