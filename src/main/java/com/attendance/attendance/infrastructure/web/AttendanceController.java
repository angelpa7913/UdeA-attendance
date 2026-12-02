package com.attendance.attendance.infrastructure.web;

import java.time.Clock;
import java.util.Map;
import java.util.Optional;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.server.ResponseStatusException;

import com.attendance.attendance.api.CountAttendeesUseCase;
import com.attendance.attendance.api.RegisterAttendanceUseCase;
import com.attendance.attendance.api.RegistrationResult;
import com.attendance.identity.api.CurrentUser;
import com.attendance.identity.api.GetCurrentUserUseCase;
import com.attendance.session.api.GetCurrentTokenUseCase;
import com.attendance.session.api.ValidateTokenUseCase;
import com.attendance.session.api.ValidatedSession;

import jakarta.servlet.http.HttpSession;

/**
 * <h2>Propósito</h2>
 * Controlador delgado: el participante llega desde el QR y ve el resultado.
 *
 * <h2>Responsabilidad SOLID</h2>
 * S: valida, llama el caso de uso y responde.<br>
 *
 * <h2>Entradas / salidas</h2>
 * <ul>
 *   <li>{@code GET /attend?t=token} (pública) → con sesión: vista {@code attend/result};
 *       sin sesión: valida el token y redirige a {@code /attend/confirm}, o muestra el error.</li>
 *   <li>{@code GET /attend/confirm} (protegida) → completa el check-in pendiente tras el login.</li>
 *   <li>{@code GET /instructor/sessions/{id}/count} → JSON {@code {count}} para la proyección.</li>
 * </ul>
 *
 * <h2>Pasos a implementar</h2>
 * <ol>
 *   <li>{@code @Controller}. Constructor con {@code GetCurrentUserUseCase}, {@code RegisterAttendanceUseCase}, {@code CountAttendeesUseCase}.</li>
 *   <li>Si no hay usuario: validar el token en ese momento (vence en segundos y el login puede tardar
 *       más), guardar un {@code PendingCheckIn(token, ahora)} en la sesión HTTP y redirigir a
 *       {@code /attend/confirm}, que exige login y registra con {@code register(t, email, scannedAt)}.</li>
 *   <li>Llamar {@code register(t, user.email())} y traducir el {@code RegistrationResult} con {@code switch} a un mensaje.</li>
 *   <li>// SECURITY: no mostrar por qué falló un token más allá de "QR inválido o vencido".</li>
 *   <li>// SECURITY: evaluar si debe ser {@code POST} (con confirmación) para que un enlace reenviado no registre a otro sin querer; el token vence en segundos de todas formas.</li>
 * </ol>
 *
 * <h2>Depende de</h2>
 * <ul>
 *   <li>{@code identity.api.GetCurrentUserUseCase}</li>
 *   <li>api de attendance</li>
 * </ul>
 */
@Controller
public class AttendanceController {

    private static final String RESULT_VIEW = "attend/result";
    private static final String ATTEND_PATH = "/attend";
    private static final String CONFIRM_PATH = ATTEND_PATH + "/confirm";
    private static final String REDIRECT_TO_CONFIRM = "redirect:" + CONFIRM_PATH;
    private static final String REDIRECT_HOME = "redirect:/";
    private static final String PENDING_CHECK_IN = PendingCheckIn.class.getName();

    private final GetCurrentUserUseCase getCurrentUser;
    private final RegisterAttendanceUseCase registerAttendance;
    private final CountAttendeesUseCase countAttendees;
    private final GetCurrentTokenUseCase getCurrentToken;
    private final ValidateTokenUseCase validateToken;
    private final Clock clock;

    public AttendanceController(GetCurrentUserUseCase getCurrentUser, RegisterAttendanceUseCase registerAttendance,
            CountAttendeesUseCase countAttendees, GetCurrentTokenUseCase getCurrentToken,
            ValidateTokenUseCase validateToken, Clock clock) {
        this.getCurrentUser = getCurrentUser;
        this.registerAttendance = registerAttendance;
        this.countAttendees = countAttendees;
        this.getCurrentToken = getCurrentToken;
        this.validateToken = validateToken;
        this.clock = clock;
    }

    // Ruta pública: con sesión registra de una vez; sin sesión valida ya (el QR vence en segundos)
    // y deja un check-in pendiente que se completa al volver del login.
    @GetMapping(ATTEND_PATH)
    public String attend(@RequestParam("t") String token, HttpSession httpSession, Model model) {
        final Optional<CurrentUser> user = getCurrentUser.currentUser();
        if (user.isPresent()) {
            return showResult(registerAttendance.register(token, user.get().email()), model);
        }
        return holdUntilLogin(token, httpSession, model);
    }

    // Ruta protegida: Spring Security manda al login y vuelve aquí después.
    @GetMapping(CONFIRM_PATH)
    public String confirm(HttpSession httpSession, Model model) {
        final Object pending = httpSession.getAttribute(PENDING_CHECK_IN);
        // SECURITY: un check-in pendiente se usa una sola vez.
        httpSession.removeAttribute(PENDING_CHECK_IN);
        if (!(pending instanceof PendingCheckIn checkIn)) {
            return REDIRECT_HOME;
        }
        return showResult(registerAttendance.register(checkIn.token(), currentEmail(), checkIn.scannedAt()), model);
    }

    // SECURITY: el instante del escaneo lo fija el servidor y vive en la sesión HTTP (lado servidor);
    // el cliente no puede alterarlo. Spring Security conserva los atributos al cambiar el id de sesión.
    private String holdUntilLogin(String token, HttpSession httpSession, Model model) {
        final Optional<ValidatedSession> validated = validateToken.validate(token);
        if (validated.isEmpty()) {
            return showResult(new RegistrationResult.InvalidToken(), model);
        }
        if (!validated.get().open()) {
            return showResult(new RegistrationResult.SessionClosed(), model);
        }
        httpSession.setAttribute(PENDING_CHECK_IN, new PendingCheckIn(token, clock.instant()));
        return REDIRECT_TO_CONFIRM;
    }

    private static String showResult(RegistrationResult result, Model model) {
        model.addAttribute("status", statusOf(result));
        if (result instanceof RegistrationResult.Registered registered) {
            model.addAttribute("registeredAt", registered.registeredAt());
        }
        return RESULT_VIEW;
    }

    @GetMapping("/instructor/sessions/{id}/count")
    @ResponseBody
    public ResponseEntity<Map<String, Long>> count(@PathVariable long id) {
        // SECURITY: el token solo existe para el instructor dueño de una sesión abierta.
        if (getCurrentToken.currentToken(id, currentEmail()).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(Map.of("count", countAttendees.countBySession(id)));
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

    private String currentEmail() {
        return getCurrentUser.currentUser().map(CurrentUser::email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }
}
