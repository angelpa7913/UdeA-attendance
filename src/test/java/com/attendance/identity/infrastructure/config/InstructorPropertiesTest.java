package com.attendance.identity.infrastructure.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

class InstructorPropertiesTest {

    @Test
    void ignoresBlankEntries() {
        assertThat(new InstructorProperties(Arrays.asList("", " ", null)).instructorEmails()).isEmpty();
    }

    @Test
    void missingListIsEmpty() {
        assertThat(new InstructorProperties(null).instructorEmails()).isEqualTo(List.of());
    }
}
