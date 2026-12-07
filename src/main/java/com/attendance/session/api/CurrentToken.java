package com.attendance.session.api;

import java.time.Instant;

public record CurrentToken(String value, Instant expiresAt) {
}
