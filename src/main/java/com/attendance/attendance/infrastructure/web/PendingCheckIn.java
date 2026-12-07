package com.attendance.attendance.infrastructure.web;

import java.io.Serializable;
import java.time.Instant;

record PendingCheckIn(String token, Instant scannedAt) implements Serializable {
}
