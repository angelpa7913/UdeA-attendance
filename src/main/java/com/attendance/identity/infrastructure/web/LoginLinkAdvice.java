package com.attendance.identity.infrastructure.web;

import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import com.attendance.identity.infrastructure.security.SecurityConfig;

/**
 * <h2>Propósito</h2>
 * Agrega a todas las vistas la ruta que inicia el login ({@code loginPath}), para que ninguna
 * plantilla escriba a mano el id del registro OIDC.
 *
 * <h2>Responsabilidad SOLID</h2>
 * S: solo publica un dato en el modelo. Si se renombra el registro OIDC, se cambia en
 * {@code SecurityConfig.REGISTRATION_ID} y en el YAML, nunca en las plantillas.
 *
 * <h2>Depende de</h2>
 * <ul>
 *   <li>{@code SecurityConfig}</li>
 * </ul>
 */
@ControllerAdvice
public class LoginLinkAdvice {

    @ModelAttribute("loginPath")
    public String loginPath() {
        return SecurityConfig.LOGIN_PATH;
    }
}
