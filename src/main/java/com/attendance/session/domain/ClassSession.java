package com.attendance.session.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import com.attendance.shared.domain.EmailAddress;

public final class ClassSession {

    private final Long id;
    private final long courseId;
    private final String instructorEmail;
    private final String secret;
    private final Instant openedAt;
    private final Instant closedAt;

    private ClassSession(Long id, long courseId, String instructorEmail, String secret, Instant openedAt,
            Instant closedAt) {
        if (courseId <= 0) {
            throw new IllegalArgumentException("El id del curso debe ser positivo");
        }
        if (secret == null || secret.isBlank()) {
            throw new IllegalArgumentException("El secreto de la sesión es obligatorio");
        }
        if (openedAt == null) {
            throw new IllegalArgumentException("La hora de apertura es obligatoria");
        }
        this.id = id;
        this.courseId = courseId;
        this.instructorEmail = new EmailAddress(instructorEmail).value();
        this.secret = secret;
        this.openedAt = openedAt;
        this.closedAt = closedAt;
    }

    public static ClassSession open(long courseId, String instructorEmail, String secret, Instant now) {
        return new ClassSession(null, courseId, instructorEmail, secret, now, null);
    }

    public static ClassSession restore(long id, long courseId, String instructorEmail, String secret,
            Instant openedAt, Instant closedAt) {
        return new ClassSession(id, courseId, instructorEmail, secret, openedAt, closedAt);
    }

    public ClassSession close(Instant now) {
        return isOpen() ? new ClassSession(id, courseId, instructorEmail, secret, openedAt, now) : this;
    }

    public ClassSession close(Instant now, Duration maxDuration) {
        final Instant expiresAt = expiresAt(maxDuration);
        return close(now.isAfter(expiresAt) ? expiresAt : now);
    }

    public boolean isOpen() {
        return closedAt == null;
    }

    public boolean isOpenAt(Instant now, Duration maxDuration) {
        return isOpen() && now.isBefore(expiresAt(maxDuration));
    }

    public Instant expiresAt(Duration maxDuration) {
        return openedAt.plus(maxDuration);
    }

    public boolean isOwnedBy(String email) {
        return instructorEmail.equalsIgnoreCase(email);
    }

    public Optional<Long> id() {
        return Optional.ofNullable(id);
    }

    public long courseId() {
        return courseId;
    }

    public String instructorEmail() {
        return instructorEmail;
    }

    public String secret() {
        return secret;
    }

    public Instant openedAt() {
        return openedAt;
    }

    public Optional<Instant> closedAt() {
        return Optional.ofNullable(closedAt);
    }
}
