package com.attendance.session.api;

public record ValidatedSession(long sessionId, long courseId, boolean open) {
}
