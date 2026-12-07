package com.attendance.enrollment.application;

import java.util.Optional;

import org.springframework.stereotype.Service;

import com.attendance.enrollment.api.CheckEnrollmentUseCase;
import com.attendance.enrollment.application.port.out.EnrollmentQueries;
import com.attendance.shared.domain.EmailAddress;

@Service
public class CheckEnrollmentService implements CheckEnrollmentUseCase {

    private final EnrollmentQueries enrollmentQueries;

    public CheckEnrollmentService(EnrollmentQueries enrollmentQueries) {
        this.enrollmentQueries = enrollmentQueries;
    }

    @Override
    public Optional<Long> findParticipantId(String email, long courseId) {
        return enrollmentQueries.findParticipantIdEnrolled(EmailAddress.normalize(email), courseId);
    }
}
