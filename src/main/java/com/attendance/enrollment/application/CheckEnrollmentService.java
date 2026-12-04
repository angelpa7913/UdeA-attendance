package com.attendance.enrollment.application;

import java.util.Optional;

import org.springframework.stereotype.Service;

import com.attendance.enrollment.api.CheckEnrollmentUseCase;
import com.attendance.enrollment.application.port.out.EnrollmentRepository;
import com.attendance.shared.domain.EmailAddress;

/**
 * <h2>Propósito</h2>
 * Implementa {@code CheckEnrollmentUseCase}.
 *
 * <h2>Responsabilidad SOLID</h2>
 * S: un caso de uso. D: recibe el repositorio por constructor.<br>
 *
 * <h2>Entradas / salidas</h2>
 * <ul>
 *   <li>Entrada: email, courseId.</li>
 *   <li>Salida: {@code Optional<Long>}.</li>
 * </ul>
 *
 * <h2>Depende de</h2>
 * <ul>
 *   <li>{@code EnrollmentRepository} (port.out)</li>
 * </ul>
 */
@Service
public class CheckEnrollmentService implements CheckEnrollmentUseCase {

    private final EnrollmentRepository enrollmentRepository;

    public CheckEnrollmentService(EnrollmentRepository enrollmentRepository) {
        this.enrollmentRepository = enrollmentRepository;
    }

    @Override
    public Optional<Long> findParticipantId(String email, long courseId) {
        return enrollmentRepository.findParticipantIdEnrolled(EmailAddress.normalize(email), courseId);
    }
}
