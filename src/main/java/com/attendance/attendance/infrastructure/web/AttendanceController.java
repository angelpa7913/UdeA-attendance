package com.attendance.attendance.infrastructure.web;

import java.time.Instant;
import java.time.ZoneId;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.attendance.attendance.api.CheckInPreparation;
import com.attendance.attendance.api.PrepareCheckInUseCase;
import com.attendance.attendance.api.RegisterAttendanceUseCase;
import com.attendance.attendance.api.RegistrationResult;
import com.attendance.identity.api.CurrentUser;
import com.attendance.shared.config.AttendanceProperties;

import jakarta.servlet.http.HttpSession;

@Controller
public class AttendanceController {

    private static final String RESULT_VIEW = "attend/result";
    private static final String CONFIRM_VIEW = "attend/confirm";
    private static final String ATTEND_PATH = "/attend";
    private static final String CONFIRM_PATH = ATTEND_PATH + "/confirm";
    private static final String REDIRECT_TO_CONFIRM = "redirect:" + CONFIRM_PATH;
    private static final String REDIRECT_HOME = "redirect:/";
    private static final String PENDING_CHECK_IN = PendingCheckIn.class.getName();

    private final PrepareCheckInUseCase prepareCheckIn;
    private final RegisterAttendanceUseCase registerAttendance;
    private final ZoneId timeZone;

    public AttendanceController(PrepareCheckInUseCase prepareCheckIn, RegisterAttendanceUseCase registerAttendance,
            AttendanceProperties properties) {
        this.prepareCheckIn = prepareCheckIn;
        this.registerAttendance = registerAttendance;
        this.timeZone = properties.timeZone();
    }

    @GetMapping(ATTEND_PATH)
    public String attend(@RequestParam("t") String token, HttpSession httpSession, Model model) {
        return switch (prepareCheckIn.prepare(token)) {
            case CheckInPreparation.Ready ready -> holdPending(token, ready.scannedAt(), httpSession);
            case CheckInPreparation.Rejected rejected -> showResult(rejected.reason(), model);
        };
    }

    @GetMapping(CONFIRM_PATH)
    public String confirmation(HttpSession httpSession, CurrentUser user, Model model) {
        if (!(httpSession.getAttribute(PENDING_CHECK_IN) instanceof PendingCheckIn)) {
            return REDIRECT_HOME;
        }
        model.addAttribute("currentUser", user);
        return CONFIRM_VIEW;
    }

    @PostMapping(CONFIRM_PATH)
    public String confirm(HttpSession httpSession, CurrentUser user, Model model) {
        final Object pending = httpSession.getAttribute(PENDING_CHECK_IN);
        httpSession.removeAttribute(PENDING_CHECK_IN);
        if (!(pending instanceof PendingCheckIn checkIn)) {
            return REDIRECT_HOME;
        }
        return showResult(registerAttendance.register(checkIn.token(), user.email(), checkIn.scannedAt()), model);
    }

    private static String holdPending(String token, Instant scannedAt, HttpSession httpSession) {
        httpSession.setAttribute(PENDING_CHECK_IN, new PendingCheckIn(token, scannedAt));
        return REDIRECT_TO_CONFIRM;
    }

    private String showResult(RegistrationResult result, Model model) {
        model.addAttribute("status", statusOf(result));
        if (result instanceof RegistrationResult.Registered registered) {
            model.addAttribute("registeredAt", registered.registeredAt().atZone(timeZone));
        }
        return RESULT_VIEW;
    }

    private static CheckInStatus statusOf(RegistrationResult result) {
        return switch (result) {
            case RegistrationResult.Registered registered -> CheckInStatus.REGISTERED;
            case RegistrationResult.InvalidToken invalid -> CheckInStatus.INVALID_TOKEN;
            case RegistrationResult.SessionClosed closed -> CheckInStatus.SESSION_CLOSED;
            case RegistrationResult.NotEnrolled notEnrolled -> CheckInStatus.NOT_ENROLLED;
            case RegistrationResult.AlreadyRegistered already -> CheckInStatus.ALREADY_REGISTERED;
        };
    }
}
