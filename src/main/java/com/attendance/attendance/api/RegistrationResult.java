package com.attendance.attendance.api;

import java.time.Instant;

public sealed interface RegistrationResult {

    record Registered(long sessionId, Instant registeredAt) implements RegistrationResult {
    }

    record InvalidToken() implements RegistrationResult {
    }

    record SessionClosed() implements RegistrationResult {
    }

    record NotEnrolled() implements RegistrationResult {
    }

    record AlreadyRegistered() implements RegistrationResult {
    }
}
