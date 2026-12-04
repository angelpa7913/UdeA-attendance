package com.attendance.identity.application.port.out;

import java.util.Optional;

import com.attendance.identity.api.Role;

/**
 * <h2>Propósito</h2>
 * Puerto de salida: lee los datos crudos del usuario de la sesión HTTP actual.
 *
 * <h2>Responsabilidad SOLID</h2>
 * D: el servicio no conoce {@code SecurityContextHolder}; depende de esta interfaz.<br>
 * L: en pruebas se reemplaza por un fake en memoria.<br>
 *
 * <h2>Entradas / salidas</h2>
 * <ul>
 *   <li>Entrada: ninguna.</li>
 *   <li>Salida: {@code Optional<AuthenticatedUser>} con sub, email, nombre y rol.</li>
 * </ul>
 *
 * <h2>Depende de</h2>
 * <ul>
 *   <li>{@code Role} (api)</li>
 * </ul>
 */
public interface AuthenticatedUserProvider {

    Optional<AuthenticatedUser> authenticatedUser();

    /** Datos del usuario de la sesión, con el correo ya normalizado y el rol asignado al iniciar sesión. */
    record AuthenticatedUser(String id, String email, String displayName, Role role) {
    }
}
