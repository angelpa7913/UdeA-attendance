package com.attendance.identity.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.attendance.identity.api.CurrentUser;
import com.attendance.identity.api.Role;
import com.attendance.identity.application.port.out.AuthenticatedUserProvider.AuthenticatedUser;

/**
 * <h2>Propósito</h2>
 * Escenarios de {@code GetCurrentUserService}. El rol ya llega calculado desde el inicio de sesión;
 * sus reglas se prueban en {@code RoleResolverTest}.
 */
class GetCurrentUserServiceTest {

    @Test
    void returnsEmptyWhenNoAuthenticatedUser() {
        assertThat(new GetCurrentUserService(Optional::empty).currentUser()).isEmpty();
    }

    @Test
    void keepsTheRoleAssignedAtLogin() {
        final AuthenticatedUser user = new AuthenticatedUser("sub-1", "ana@example.com", "Ana Prueba", Role.INSTRUCTOR);

        assertThat(new GetCurrentUserService(() -> Optional.of(user)).currentUser())
                .contains(new CurrentUser("sub-1", "ana@example.com", "Ana Prueba", Role.INSTRUCTOR));
    }
}
