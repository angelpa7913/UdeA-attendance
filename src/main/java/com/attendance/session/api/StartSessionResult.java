package com.attendance.session.api;

public sealed interface StartSessionResult {

    record Started(long sessionId) implements StartSessionResult {
    }

    record NotCourseOwner() implements StartSessionResult {
    }

    record AlreadyOpen(long sessionId) implements StartSessionResult {
    }
}
