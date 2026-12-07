package com.attendance.enrollment.infrastructure.identity;

import org.springframework.stereotype.Component;

import com.attendance.enrollment.api.CheckInstructorUseCase;
import com.attendance.identity.api.InstructorDirectory;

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
