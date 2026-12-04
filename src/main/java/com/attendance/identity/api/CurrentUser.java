package com.attendance.identity.api;

/**
 * <h2>Propósito</h2>
 * DTO inmutable con los datos del usuario autenticado que otros módulos necesitan.
 *
 * <h2>Responsabilidad SOLID</h2>
 * S: solo transporta datos. No expone tipos de Spring Security ({@code OidcUser}) fuera del módulo.<br>
 *
 * <h2>Entradas / salidas</h2>
 * <ul>
 *   <li>Componentes: {@code String id} (claim {@code sub}), {@code String email}, {@code String displayName}, {@code Role role}.</li>
 * </ul>
 *
 * <h2>Depende de</h2>
 * <ul>
 *   <li>{@code Role} (api).</li>
 * </ul>
 */
public record CurrentUser(String id, String email, String displayName, Role role) {

    public CurrentUser {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("El id del usuario no puede estar en blanco");
        }
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("El correo del usuario no puede estar en blanco");
        }
    }

    public boolean isInstructor() {
        return role == Role.INSTRUCTOR;
    }
}
