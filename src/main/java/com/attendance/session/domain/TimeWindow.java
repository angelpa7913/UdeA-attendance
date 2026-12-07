package com.attendance.session.domain;

import java.time.Instant;

public record TimeWindow(long number) {

    public static TimeWindow of(Instant instant, long windowSeconds) {
        requirePositive(windowSeconds);
        return new TimeWindow(Math.floorDiv(instant.getEpochSecond(), windowSeconds));
    }

    public boolean isWithinTolerance(TimeWindow current, int toleranceWindows) {
        return number <= current.number && number >= current.number - toleranceWindows;
    }

    public Instant end(long windowSeconds) {
        requirePositive(windowSeconds);
        return Instant.ofEpochSecond((number + 1) * windowSeconds);
    }

    private static void requirePositive(long windowSeconds) {
        if (windowSeconds <= 0) {
            throw new IllegalArgumentException("La duración de la ventana debe ser positiva");
        }
    }
}
