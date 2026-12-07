package com.attendance.attendance.api;

import java.time.Instant;

public interface RegisterAttendanceUseCase {

    RegistrationResult register(String rawToken, String participantEmail, Instant scannedAt);
}
