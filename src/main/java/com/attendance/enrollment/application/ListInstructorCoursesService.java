package com.attendance.enrollment.application;

import java.util.List;

import org.springframework.stereotype.Service;

import com.attendance.enrollment.api.CourseSummary;
import com.attendance.enrollment.api.ListInstructorCoursesUseCase;
import com.attendance.enrollment.application.port.out.EnrollmentQueries;
import com.attendance.enrollment.domain.Course;

@Service
public class ListInstructorCoursesService implements ListInstructorCoursesUseCase {

    private final EnrollmentQueries enrollmentQueries;

    public ListInstructorCoursesService(EnrollmentQueries enrollmentQueries) {
        this.enrollmentQueries = enrollmentQueries;
    }

    @Override
    public List<CourseSummary> coursesOf(String instructorEmail) {
        return enrollmentQueries.findCoursesByInstructor(instructorEmail).stream()
                .map(ListInstructorCoursesService::toSummary)
                .toList();
    }

    private static CourseSummary toSummary(Course course) {
        return new CourseSummary(course.id().orElseThrow(), course.code(), course.group(), course.name());
    }
}
