package com.attendance.session.domain;

import java.time.Instant;

public record QrPolicy(long windowSeconds, int toleranceWindows) {

    public QrPolicy {
        if (windowSeconds <= 0) {
            throw new IllegalArgumentException("La duración de la ventana debe ser positiva");
        }
        if (toleranceWindows < 0) {
            throw new IllegalArgumentException("La tolerancia no puede ser negativa");
        }
    }

    public TimeWindow windowAt(Instant instant) {
        return TimeWindow.of(instant, windowSeconds);
    }

    public Instant endOf(TimeWindow window) {
        return window.end(windowSeconds);
    }

    public boolean accepts(long tokenWindow, Instant scannedAt) {
        return new TimeWindow(tokenWindow).isWithinTolerance(windowAt(scannedAt), toleranceWindows);
    }
}
