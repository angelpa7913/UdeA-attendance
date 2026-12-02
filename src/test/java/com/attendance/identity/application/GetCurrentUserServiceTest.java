package com.attendance.identity.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.attendance.identity.api.CurrentUser;
import com.attendance.identity.application.port.out.AuthenticatedUserProvider.AuthenticatedUser;
import com.attendance.shared.config.AttendanceProperties;

/**
 * <h2>Propósito</h2>
 * Escenarios de {@code GetCurrentUserService}.
 *
 * <h2>Responsabilidad SOLID</h2>
 * Prueba unitaria: se ejecuta sin levantar Spring (Mockito o adaptadores en memoria).<br>
 *
 * <h2>Entradas / salidas</h2>
 * <ul>
 *   <li>Entrada: escenarios descritos en cada método.</li>
 *   <li>Salida: aserciones sobre el resultado.</li>
 * </ul>
 *
 * <h2>Pasos a implementar</h2>
 * <ol>
 *   <li>Crear los dobles de prueba (mocks o fakes en memoria) de cada puerto.</li>
 *   <li>Usar {@code Clock.fixed(...)} cuando el tiempo importe.</li>
 *   <li>Implementar cada escenario y quitar {@code @Disabled}.</li>
 * </ol>
 *
 * <h2>Depende de</h2>
 * <ul>
 *   <li>{@code GetCurrentUserService}</li>
 *   <li>Fakes de {@code AuthenticatedUserProvider} e {@code InstructorDirectory}</li>
 * </ul>
 */
class GetCurrentUserServiceTest {

    private static final AuthenticatedUser USER =
            new AuthenticatedUser("sub-1", "ana@example.com", "Ana Prueba");
    private static final AttendanceProperties NO_ALLOWLIST = properties(List.of());

    @Test
    void returnsEmptyWhenNoAuthenticatedUser() {
        final GetCurrentUserService service = new GetCurrentUserService(Optional::empty, email -> true, NO_ALLOWLIST);

        assertThat(service.currentUser()).isEmpty();
    }

    @Test
    void assignsInstructorRoleWhenDirectorySaysSo() {
        final GetCurrentUserService service =
                new GetCurrentUserService(() -> Optional.of(USER), email -> true, NO_ALLOWLIST);

        assertThat(service.currentUser()).map(CurrentUser::role).contains("INSTRUCTOR");
    }

    @Test
    void assignsParticipantRoleByDefault() {
        final GetCurrentUserService service =
                new GetCurrentUserService(() -> Optional.of(USER), email -> false, NO_ALLOWLIST);

        assertThat(service.currentUser()).map(CurrentUser::role).contains("PARTICIPANT");
    }

    @Test
    void assignsInstructorRoleWhenEmailIsInConfiguredListEvenWithoutCourses() {
        final GetCurrentUserService service = new GetCurrentUserService(() -> Optional.of(USER), email -> false,
                properties(List.of("ANA@example.com")));

        assertThat(service.currentUser()).map(CurrentUser::role).contains("INSTRUCTOR");
    }

    @Test
    void ignoresBlankEntriesInConfiguredList() {
        // Así llega INSTRUCTOR_EMAILS vacío desde el .env: no debe dar el rol a nadie.
        final AttendanceProperties properties = properties(List.of(""));

        assertThat(properties.instructorEmails()).isEmpty();
    }

    private static AttendanceProperties properties(List<String> instructorEmails) {
        return new AttendanceProperties("Institución", List.of("example.com"),
                new AttendanceProperties.Qr(20, 1, 120), instructorEmails,
                new AttendanceProperties.Session(240));
    }
}
