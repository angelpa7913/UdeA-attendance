package com.attendance.identity.infrastructure.web;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.attendance.identity.api.GetCurrentUserUseCase;

/**
 * <h2>Propósito</h2>
 * Controlador delgado de la página pública de inicio: muestra la institución y, según el usuario,
 * el botón de login, el enlace a los cursos del instructor o la indicación para el participante.
 *
 * <h2>Responsabilidad SOLID</h2>
 * S: solo arma el modelo de la portada. Existe porque la página de bienvenida automática de
 * Spring Boot no pasa por los {@code @ControllerAdvice} y {@code institutionName} llegaba vacío.<br>
 * D: depende del caso de uso {@code GetCurrentUserUseCase}, no de Spring Security.
 *
 * <h2>Entradas / salidas</h2>
 * <ul>
 *   <li>{@code GET /} → vista {@code index}, con {@code currentUser} solo si hay sesión.</li>
 * </ul>
 *
 * <h2>Depende de</h2>
 * <ul>
 *   <li>{@code identity.api.GetCurrentUserUseCase}</li>
 *   <li>{@code shared.config.InstitutionModelAdvice} (pone {@code institutionName})</li>
 * </ul>
 */
@Controller
public class HomeController {

    private static final String HOME_VIEW = "index";
    private static final String CURRENT_USER = "currentUser";

    private final GetCurrentUserUseCase getCurrentUser;

    public HomeController(GetCurrentUserUseCase getCurrentUser) {
        this.getCurrentUser = getCurrentUser;
    }

    // El rol no es una authority de Spring Security (lo calcula GetCurrentUserService), por eso la
    // plantilla decide con currentUser y no con sec:authorize="hasRole(...)".
    @GetMapping("/")
    public String home(Model model) {
        getCurrentUser.currentUser().ifPresent(user -> model.addAttribute(CURRENT_USER, user));
        return HOME_VIEW;
    }
}
