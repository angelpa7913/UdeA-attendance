package com.attendance.session.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.Instant;

import org.junit.jupiter.api.Test;

/**
 * <h2>Propósito</h2>
 * Reglas puras de vencimiento de {@code ClassSession}: una sesión olvidada se considera cerrada
 * pasada la duración máxima, sin hilos ni tareas programadas.
 */
class ClassSessionTest {

    private static final Instant OPENED_AT = Instant.ofEpochSecond(10_000);
    private static final Duration MAX = Duration.ofHours(4);
    private static final Instant EXPIRES_AT = OPENED_AT.plus(MAX);

    @Test
    void isOpenBeforeMaxDuration() {
        assertThat(openSession().isOpenAt(EXPIRES_AT.minusSeconds(1), MAX)).isTrue();
    }

    @Test
    void isClosedOnceMaxDurationIsReached() {
        assertThat(openSession().isOpenAt(EXPIRES_AT, MAX)).isFalse();
        // El estado guardado no cambia: nadie la cerró, solo venció.
        assertThat(openSession().isOpen()).isTrue();
    }

    @Test
    void isClosedAtAnyTimeAfterBeingClosed() {
        final ClassSession closed = openSession().close(OPENED_AT.plusSeconds(60));

        assertThat(closed.isOpenAt(OPENED_AT.plusSeconds(61), MAX)).isFalse();
    }

    @Test
    void closingAnExpiredSessionRecordsTheExpiryInstant() {
        final ClassSession closed = openSession().close(EXPIRES_AT.plus(Duration.ofDays(2)), MAX);

        assertThat(closed.closedAt()).contains(EXPIRES_AT);
    }

    @Test
    void closingBeforeExpiryRecordsTheCurrentInstant() {
        final Instant now = OPENED_AT.plus(Duration.ofMinutes(90));

        assertThat(openSession().close(now, MAX).closedAt()).contains(now);
    }

    @Test
    void rejectsInvalidDataWhereItIsCreated() {
        assertThatThrownBy(() -> ClassSession.open(0L, "profe@x.com", "secreto", OPENED_AT))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> ClassSession.open(9L, "profe@x.com", " ", OPENED_AT))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> ClassSession.open(9L, "profe@x.com", "secreto", null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> ClassSession.open(9L, "sin-arroba", "secreto", OPENED_AT))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private static ClassSession openSession() {
        return ClassSession.restore(1L, 9L, "profe@x.com", "secreto", OPENED_AT, null);
    }
}
