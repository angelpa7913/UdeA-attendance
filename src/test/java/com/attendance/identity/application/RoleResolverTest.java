package com.attendance.identity.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.attendance.identity.api.Role;
import com.attendance.shared.config.AttendanceProperties;

/**
 * <h2>Propósito</h2>
 * Escenarios de {@code RoleResolver}: la regla que decide el rol al iniciar sesión.
 */
class RoleResolverTest {

    private static final String EMAIL = "ana@example.com";

    @Test
    void assignsInstructorRoleWhenDirectorySaysSo() {
        assertThat(new RoleResolver(email -> true, properties(List.of())).roleOf(EMAIL)).isEqualTo(Role.INSTRUCTOR);
    }

    @Test
    void assignsParticipantRoleByDefault() {
        assertThat(new RoleResolver(email -> false, properties(List.of())).roleOf(EMAIL)).isEqualTo(Role.PARTICIPANT);
    }

    @Test
    void assignsInstructorRoleWhenEmailIsInConfiguredListEvenWithoutCourses() {
        assertThat(new RoleResolver(email -> false, properties(List.of("ANA@example.com"))).roleOf(EMAIL))
                .isEqualTo(Role.INSTRUCTOR);
    }

    @Test
    void ignoresBlankEntriesInConfiguredList() {
        // Así llega INSTRUCTOR_EMAILS vacío desde el .env: no debe dar el rol a nadie.
        assertThat(properties(List.of("")).instructorEmails()).isEmpty();
    }

    private static AttendanceProperties properties(List<String> instructorEmails) {
        return new AttendanceProperties("Institución", List.of("example.com"),
                new AttendanceProperties.Qr(20, 1, 120, 480), instructorEmails,
                new AttendanceProperties.Session(240), ZoneOffset.UTC);
    }
}
