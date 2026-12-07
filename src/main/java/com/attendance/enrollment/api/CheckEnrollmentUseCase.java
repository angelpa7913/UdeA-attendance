package com.attendance.enrollment.api;

import java.util.Optional;

public interface CheckEnrollmentUseCase {

    Optional<Long> findParticipantId(String email, long courseId);
}
