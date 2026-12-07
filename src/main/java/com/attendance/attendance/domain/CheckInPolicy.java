package com.attendance.attendance.domain;

import java.time.Duration;
import java.time.Instant;

public record CheckInPolicy(Duration grace) {

    public CheckInPolicy {
        if (grace == null || grace.isNegative() || grace.isZero()) {
            throw new IllegalArgumentException("El plazo para confirmar debe ser positivo");
        }
    }

    public boolean accepts(Instant scannedAt, Instant now) {
        return !scannedAt.isAfter(now) && !scannedAt.isBefore(now.minus(grace));
    }
}
