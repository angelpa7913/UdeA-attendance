package com.attendance.attendance.api;

import java.time.Instant;

public sealed interface CheckInPreparation {

    record Ready(Instant scannedAt) implements CheckInPreparation {
    }

    record Rejected(RegistrationResult reason) implements CheckInPreparation {
    }
}
