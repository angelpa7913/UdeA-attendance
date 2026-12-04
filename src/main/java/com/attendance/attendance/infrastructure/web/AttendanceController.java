package com.attendance.attendance.infrastructure.web;

import java.time.Clock;
import java.time.ZoneId;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

import com.attendance.attendance.api.RegisterAttendanceUseCase;
import com.attendance.attendance.api.RegistrationResult;
import com.attendance.identity.api.CurrentUser;
import com.attendance.identity.api.GetCurrentUserUseCase;
import com.attendance.session.api.ValidateTokenUseCase;
import com.attendance.session.api.ValidatedSession;
import com.attendance.shared.config.AttendanceProperties;

import jakarta.servlet.http.HttpSession;

/**
 * <h2>Propósito</h2>
 * Controlador delgado: el participante llega desde el QR, confirma y ve el resultado.
 *
 * <h2>Responsabilidad SOLID</h2>
 * S: valida, llama el caso de uso y responde. Solo atiende al participante; el contador del
 * instructor está en {@code AttendeeCountController}.<br>
 *
 * <h2>Entradas / salidas</h2>
 * <ul>
 *   <li>{@code GET /attend?t=token} (pública) → valida el token, guarda el check-in pendiente y
 *       redirige a {@code /attend/confirm}; si el token no sirve, muestra el error. No registra.</li>
 *   <li>{@code GET /attend/confirm} (protegida: pasa por el login si hace falta) → botón
 *       "Registrar mi asistencia".</li>
 *   <li>{@code POST /attend/confirm} (protegida, con CSRF) → registra y muestra el resultado.</li>
 *   <li>La hora del registro se muestra en {@code attendance.time-zone}.</li>
 * </ul>
 *
 * <h2>Por qué hay un botón</h2>
 * SECURITY: un GET no debe tener efectos. Las vistas previas de enlaces en los chats o el prefetch del
 * navegador abren URLs sin que la persona lo decida; con el registro en un POST, eso no registra a nadie.
 *
 * <h2>Depende de</h2>
 * <ul>
 *   <li>{@code identity.api.GetCurrentUserUseCase}</li>
 *   <li>{@code session.api.ValidateTokenUseCase}</li>
 *   <li>api de attendance</li>
 * </ul>
 */
@Controller
public class AttendanceController {

    private static final String RESULT_VIEW = "attend/result";
    private static final String CONFIRM_VIEW = "attend/confirm";
    private static final String ATTEND_PATH = "/attend";
    private static final String CONFIRM_PATH = ATTEND_PATH + "/confirm";
    private static final String REDIRECT_TO_CONFIRM = "redirect:" + CONFIRM_PATH;
    private static final String REDIRECT_HOME = "redirect:/";
    private static final String PENDING_CHECK_IN = PendingCheckIn.class.getName();

    private final GetCurrentUserUseCase getCurrentUser;
    private final RegisterAttendanceUseCase registerAttendance;
    private final ValidateTokenUseCase validateToken;
    private final ZoneId timeZone;
    private final Clock clock;

    public AttendanceController(GetCurrentUserUseCase getCurrentUser, RegisterAttendanceUseCase registerAttendance,
            ValidateTokenUseCase validateToken, AttendanceProperties properties, Clock clock) {
        this.getCurrentUser = getCurrentUser;
        this.registerAttendance = registerAttendance;
        this.validateToken = validateToken;
        this.timeZone = properties.timeZone();
        this.clock = clock;
    }

    // Ruta pública: valida ya (el QR vence en segundos) y deja un check-in pendiente que se confirma
    // con el botón, después del login si la persona no tenía sesión.
    @GetMapping(ATTEND_PATH)
    public String attend(@RequestParam("t") String token, HttpSession httpSession, Model model) {
        final ValidatedSession validated = validateToken.validate(token).orElse(null);
        if (validated == null) {
            return showResult(new RegistrationResult.InvalidToken(), model);
        }
        if (!validated.open()) {
            return showResult(new RegistrationResult.SessionClosed(), model);
        }
        httpSession.setAttribute(PENDING_CHECK_IN, new PendingCheckIn(token, clock.instant()));
        return REDIRECT_TO_CONFIRM;
    }

    // Ruta protegida: Spring Security manda al login y vuelve aquí después. Solo muestra el botón.
    @GetMapping(CONFIRM_PATH)
    public String confirmation(HttpSession httpSession, Model model) {
        if (!(httpSession.getAttribute(PENDING_CHECK_IN) instanceof PendingCheckIn)) {
            return REDIRECT_HOME;
        }
        model.addAttribute("currentUser", currentUser());
        return CONFIRM_VIEW;
    }

    // SECURITY: el instante del escaneo lo fijó el servidor y vive en la sesión HTTP (lado servidor);
    // el cliente no puede alterarlo. Spring Security conserva los atributos al cambiar el id de sesión.
    @PostMapping(CONFIRM_PATH)
    public String confirm(HttpSession httpSession, Model model) {
        final Object pending = httpSession.getAttribute(PENDING_CHECK_IN);
        // SECURITY: un check-in pendiente se usa una sola vez.
        httpSession.removeAttribute(PENDING_CHECK_IN);
        if (!(pending instanceof PendingCheckIn checkIn)) {
            return REDIRECT_HOME;
        }
        final String email = currentUser().email();
        return showResult(registerAttendance.register(checkIn.token(), email, checkIn.scannedAt()), model);
    }

    private String showResult(RegistrationResult result, Model model) {
        model.addAttribute("status", statusOf(result));
        if (result instanceof RegistrationResult.Registered registered) {
            model.addAttribute("registeredAt", registered.registeredAt().atZone(timeZone));
        }
        return RESULT_VIEW;
    }

    // SECURITY: la vista no da más detalle que "QR inválido o vencido".
    private static String statusOf(RegistrationResult result) {
        return switch (result) {
            case RegistrationResult.Registered registered -> "registered";
            case RegistrationResult.InvalidToken invalid -> "invalid";
            case RegistrationResult.SessionClosed closed -> "closed";
            case RegistrationResult.NotEnrolled notEnrolled -> "not-enrolled";
            case RegistrationResult.AlreadyRegistered already -> "already";
        };
    }

    private CurrentUser currentUser() {
        return getCurrentUser.currentUser().orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }
}
