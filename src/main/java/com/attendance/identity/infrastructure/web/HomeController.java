package com.attendance.identity.infrastructure.web;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.attendance.shared.config.AttendanceProperties;

/**
 * <h2>Propósito</h2>
 * Controlador delgado de la página pública de inicio: muestra la institución y, según el usuario,
 * el botón de login, el enlace a los cursos del instructor o la indicación para el participante.
 *
 * <h2>Responsabilidad SOLID</h2>
 * S: solo arma el modelo de la portada. Existe porque la página de bienvenida automática de
 * Spring Boot no pasa por los {@code @ControllerAdvice} y {@code institutionName} llegaba vacío.
 *
 * <h2>Entradas / salidas</h2>
 * <ul>
 *   <li>{@code GET /} → vista {@code index}, con {@code allowedDomains} (se muestran siempre, para que
 *       nadie intente entrar con su correo personal). {@code currentUser} lo pone
 *       {@code CurrentUserModelAdvice}.</li>
 *   <li>{@code GET /?loginError=<código>} → además, el motivo del rechazo (lo envía
 *       {@code LoginFailureHandler}).</li>
 * </ul>
 *
 * <h2>Depende de</h2>
 * <ul>
 *   <li>{@code CurrentUserModelAdvice} (pone {@code currentUser})</li>
 *   <li>{@code shared.config.InstitutionModelAdvice} (pone {@code institutionName})</li>
 * </ul>
 */
@Controller
public class HomeController {

    private static final String HOME_VIEW = "index";
    private static final String LOGIN_ERROR = "loginError";
    private static final String ALLOWED_DOMAINS = "allowedDomains";

    private final AttendanceProperties properties;

    public HomeController(AttendanceProperties properties) {
        this.properties = properties;
    }

    // La plantilla decide con currentUser.instructor (no con sec:authorize) para no depender de Spring
    // Security en las vistas.
    // SECURITY: loginError solo se compara contra códigos conocidos en la plantilla; nunca se imprime.
    @GetMapping("/")
    public String home(@RequestParam(name = LOGIN_ERROR, required = false) String loginError, Model model) {
        model.addAttribute(ALLOWED_DOMAINS, properties.allowedEmailDomains());
        if (loginError != null) {
            model.addAttribute(LOGIN_ERROR, loginError);
        }
        return HOME_VIEW;
    }
}
