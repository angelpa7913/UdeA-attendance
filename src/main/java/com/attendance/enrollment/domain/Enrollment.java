package com.attendance.enrollment.domain;

public record Enrollment(long participantId, long courseId) {

    public Enrollment {
        if (participantId <= 0 || courseId <= 0) {
            throw new IllegalArgumentException("Los ids de la inscripción deben ser positivos");
        }
    }
}
