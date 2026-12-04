package com.attendance.identity.application;

import java.util.Optional;

import org.springframework.stereotype.Service;

import com.attendance.identity.api.CurrentUser;
import com.attendance.identity.api.GetCurrentUserUseCase;
import com.attendance.identity.application.port.out.AuthenticatedUserProvider;
import com.attendance.identity.application.port.out.AuthenticatedUserProvider.AuthenticatedUser;

/**
 * <h2>Propósito</h2>
 * Implementa {@code GetCurrentUserUseCase}: arma el {@code CurrentUser} con su rol.
 *
 * <h2>Responsabilidad SOLID</h2>
 * S: un caso de uso por servicio. El rol ya viene calculado desde el inicio de sesión
 * ({@code RoleResolver}), así que aquí no se consulta la base en cada petición.<br>
 * D: recibe su puerto por constructor; se prueba sin Spring.<br>
 *
 * <h2>Entradas / salidas</h2>
 * <ul>
 *   <li>Entrada: ninguna.</li>
 *   <li>Salida: {@code Optional<CurrentUser>}.</li>
 * </ul>
 *
 * <h2>Depende de</h2>
 * <ul>
 *   <li>{@code AuthenticatedUserProvider} (port.out)</li>
 *   <li>{@code CurrentUser}</li>
 * </ul>
 */
@Service
public class GetCurrentUserService implements GetCurrentUserUseCase {

    private final AuthenticatedUserProvider authenticatedUserProvider;

    public GetCurrentUserService(AuthenticatedUserProvider authenticatedUserProvider) {
        this.authenticatedUserProvider = authenticatedUserProvider;
    }

    @Override
    public Optional<CurrentUser> currentUser() {
        return authenticatedUserProvider.authenticatedUser().map(GetCurrentUserService::toCurrentUser);
    }

    private static CurrentUser toCurrentUser(AuthenticatedUser user) {
        return new CurrentUser(user.id(), user.email(), user.displayName(), user.role());
    }
}
