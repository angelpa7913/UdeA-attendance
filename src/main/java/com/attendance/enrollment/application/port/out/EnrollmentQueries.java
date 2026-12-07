package com.attendance.enrollment.application.port.out;

import java.util.List;
import java.util.Optional;

import com.attendance.enrollment.domain.Course;

public interface EnrollmentQueries {

    Optional<Long> findParticipantIdEnrolled(String email, long courseId);

    List<Course> findCoursesByInstructor(String email);

    boolean hasCourses(String instructorEmail);

    boolean isInstructorOf(String instructorEmail, long courseId);
}
