package com.attendance.enrollment.application.port.out;

import java.util.Collection;
import java.util.List;

import com.attendance.enrollment.domain.Course;
import com.attendance.enrollment.domain.Enrollment;
import com.attendance.enrollment.domain.Participant;

public interface EnrollmentImportRepository {

    List<Course> findCoursesByCodes(Collection<String> codes);

    List<Participant> findParticipantsByEmails(Collection<String> emails);

    Course saveCourse(Course course);

    Participant saveParticipant(Participant participant);

    int enrollAll(Collection<Enrollment> enrollments);
}
