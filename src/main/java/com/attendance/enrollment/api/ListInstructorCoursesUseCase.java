package com.attendance.enrollment.api;

import java.util.List;

public interface ListInstructorCoursesUseCase {

    List<CourseSummary> coursesOf(String instructorEmail);
}
