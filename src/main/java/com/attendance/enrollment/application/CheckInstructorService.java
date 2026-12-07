package com.attendance.enrollment.application;

import org.springframework.stereotype.Service;

import com.attendance.enrollment.api.CheckInstructorUseCase;
import com.attendance.enrollment.application.port.out.EnrollmentQueries;
import com.attendance.shared.domain.EmailAddress;

@Service
public class CheckInstructorService implements CheckInstructorUseCase {

    private final EnrollmentQueries enrollmentQueries;

    public CheckInstructorService(EnrollmentQueries enrollmentQueries) {
        this.enrollmentQueries = enrollmentQueries;
    }

    @Override
    public boolean hasCourses(String instructorEmail) {
        return enrollmentQueries.hasCourses(EmailAddress.normalize(instructorEmail));
    }

    @Override
    public boolean teaches(String instructorEmail, long courseId) {
        return enrollmentQueries.isInstructorOf(EmailAddress.normalize(instructorEmail), courseId);
    }
}
