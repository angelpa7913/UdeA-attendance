package com.attendance.identity.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.attendance.identity.api.Role;
import com.attendance.identity.domain.InstructorAllowlist;

/**
 * <h2>Propósito</h2>
 * Escenarios de {@code RoleResolver}: la regla que decide el rol al iniciar sesión.
 */
class RoleResolverTest {

    private static final String EMAIL = "ana@example.com";

    @Test
    void assignsInstructorRoleWhenDirectorySaysSo() {
        assertThat(new RoleResolver(email -> true, allowlist(List.of())).roleOf(EMAIL)).isEqualTo(Role.INSTRUCTOR);
    }

    @Test
    void assignsParticipantRoleByDefault() {
        assertThat(new RoleResolver(email -> false, allowlist(List.of())).roleOf(EMAIL)).isEqualTo(Role.PARTICIPANT);
    }

    @Test
    void assignsInstructorRoleWhenEmailIsInConfiguredListEvenWithoutCourses() {
        assertThat(new RoleResolver(email -> false, allowlist(List.of("ANA@example.com"))).roleOf(EMAIL))
                .isEqualTo(Role.INSTRUCTOR);
    }

    private static InstructorAllowlist allowlist(List<String> instructorEmails) {
        return new InstructorAllowlist(instructorEmails);
    }
}
