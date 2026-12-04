package com.attendance.identity.infrastructure.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * <h2>Propósito</h2>
 * Escenarios de {@code InstructorProperties}: la lista de instructores iniciales nunca da el rol por error.
 */
class InstructorPropertiesTest {

    @Test
    void ignoresBlankEntries() {
        // Así llega INSTRUCTOR_EMAILS vacío desde el .env: no debe dar el rol a nadie.
        assertThat(new InstructorProperties(Arrays.asList("", " ", null)).instructorEmails()).isEmpty();
    }

    @Test
    void missingListIsEmpty() {
        assertThat(new InstructorProperties(null).instructorEmails()).isEqualTo(List.of());
    }
}
