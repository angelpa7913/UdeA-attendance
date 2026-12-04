package com.attendance.enrollment.application;

import org.springframework.stereotype.Service;

import com.attendance.enrollment.api.CheckInstructorUseCase;
import com.attendance.enrollment.application.port.out.EnrollmentRepository;
import com.attendance.shared.domain.EmailAddress;

/**
 * <h2>Propósito</h2>
 * Implementa {@code CheckInstructorUseCase} con una consulta de existencia.
 *
 * <h2>Depende de</h2>
 * <ul>
 *   <li>{@code EnrollmentRepository} (port.out)</li>
 * </ul>
 */
@Service
public class CheckInstructorService implements CheckInstructorUseCase {

    private final EnrollmentRepository enrollmentRepository;

    public CheckInstructorService(EnrollmentRepository enrollmentRepository) {
        this.enrollmentRepository = enrollmentRepository;
    }

    @Override
    public boolean hasCourses(String instructorEmail) {
        return enrollmentRepository.hasCourses(EmailAddress.normalize(instructorEmail));
    }
}
