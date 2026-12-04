package com.attendance.enrollment.infrastructure.identity;

import org.springframework.stereotype.Component;

import com.attendance.enrollment.api.CheckInstructorUseCase;
import com.attendance.identity.api.InstructorDirectory;

/**
 * <h2>Propósito</h2>
 * Implementa {@code InstructorDirectory} (de identity): es instructor quien tenga al menos un curso a su nombre.
 *
 * <h2>Responsabilidad SOLID</h2>
 * D: enrollment cumple el contrato que identity definió; identity no conoce enrollment.<br>
 *
 * <h2>Entradas / salidas</h2>
 * <ul>
 *   <li>Entrada: email.</li>
 *   <li>Salida: {@code boolean}.</li>
 * </ul>
 *
 * <h2>Depende de</h2>
 * <ul>
 *   <li>{@code identity.api.InstructorDirectory}</li>
 *   <li>{@code CheckInstructorUseCase} (api propia)</li>
 * </ul>
 */
@Component
public class EnrollmentInstructorDirectory implements InstructorDirectory {

    private final CheckInstructorUseCase checkInstructor;

    public EnrollmentInstructorDirectory(CheckInstructorUseCase checkInstructor) {
        this.checkInstructor = checkInstructor;
    }

    @Override
    public boolean isInstructor(String email) {
        return checkInstructor.hasCourses(email);
    }
}
