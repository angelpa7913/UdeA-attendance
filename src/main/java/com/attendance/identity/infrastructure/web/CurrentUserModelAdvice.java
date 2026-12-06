package com.attendance.identity.infrastructure.web;

import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import com.attendance.identity.api.CurrentUser;
import com.attendance.identity.api.GetCurrentUserUseCase;

/**
 * <h2>Propósito</h2>
 * Pone {@code currentUser} en el modelo de todas las vistas, para que el encabezado común
 * ({@code templates/fragments/layout.html}) muestre el nombre y "Cerrar sesión" en cualquier página,
 * incluidas las de error.
 *
 * <h2>Responsabilidad SOLID</h2>
 * S: solo publica un dato en el modelo. Sin sesión el atributo queda en {@code null} y las plantillas
 * lo comprueban con {@code currentUser == null}.<br>
 * D: depende del caso de uso {@code GetCurrentUserUseCase}, no de Spring Security.
 *
 * <h2>Costo</h2>
 * Corre en cada petición a un controlador (también en las de JSON e imagen, donde el modelo se
 * ignora). Es barato: solo lee el contexto de seguridad, sin consultar la base de datos.
 *
 * <h2>Depende de</h2>
 * <ul>
 *   <li>{@code identity.api.GetCurrentUserUseCase}</li>
 * </ul>
 */
@ControllerAdvice
public class CurrentUserModelAdvice {

    private final GetCurrentUserUseCase getCurrentUser;

    public CurrentUserModelAdvice(GetCurrentUserUseCase getCurrentUser) {
        this.getCurrentUser = getCurrentUser;
    }

    @ModelAttribute("currentUser")
    public CurrentUser currentUser() {
        return getCurrentUser.currentUser().orElse(null);
    }
}
