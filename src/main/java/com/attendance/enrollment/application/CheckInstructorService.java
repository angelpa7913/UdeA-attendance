package com.attendance.enrollment.application;

import org.springframework.stereotype.Service;

import com.attendance.enrollment.api.CheckInstructorUseCase;
import com.attendance.enrollment.application.port.out.EnrollmentQueries;
import com.attendance.shared.domain.EmailAddress;

/**
 * <h2>Propósito</h2>
 * Implementa {@code CheckInstructorUseCase} con una consulta de existencia.
 *
 * <h2>Depende de</h2>
 * <ul>
 *   <li>{@code EnrollmentQueries} (port.out)</li>
 * </ul>
 */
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
