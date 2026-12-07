package com.attendance.session.domain;

import java.time.Duration;
import java.time.Instant;

public record SessionPolicy(Duration maxDuration) {

    public SessionPolicy {
        if (maxDuration == null || maxDuration.isNegative() || maxDuration.isZero()) {
            throw new IllegalArgumentException("La duración máxima de la sesión debe ser positiva");
        }
    }

    public boolean isOpen(ClassSession session, Instant now) {
        return session.isOpenAt(now, maxDuration);
    }

    public ClassSession close(ClassSession session, Instant now) {
        return session.close(now, maxDuration);
    }
}
