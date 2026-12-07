package com.attendance.session.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;

import org.junit.jupiter.api.Test;

class QrTokenTest {

    @Test
    void serializeAndParseRoundTrip() {
        final QrToken token = new QrToken(12L, 345L, "firma_-1");

        assertThat(QrToken.parse(token.serialize())).contains(token);
    }

    @Test
    void rejectsWrongNumberOfParts() {
        assertThat(QrToken.parse("1.2")).isEmpty();
        assertThat(QrToken.parse("1.2.3.4")).isEmpty();
    }

    @Test
    void rejectsNonNumericParts() {
        assertThat(QrToken.parse("abc.2.sig")).isEmpty();
    }

    @Test
    void rejectsEmptySignature() {
        assertThat(QrToken.parse("1.2.")).isEmpty();
    }

    @Test
    void rejectsOversizedToken() {
        assertThat(QrToken.parse("1.2." + "a".repeat(500))).isEmpty();
    }

    @Test
    void timeWindowIsEpochSecondsDividedByDuration() {
        assertThat(TimeWindow.of(Instant.ofEpochSecond(100), 20).number()).isEqualTo(5);
        assertThat(TimeWindow.of(Instant.ofEpochSecond(119), 20).number()).isEqualTo(5);
        assertThat(TimeWindow.of(Instant.ofEpochSecond(120), 20).number()).isEqualTo(6);
    }
}
