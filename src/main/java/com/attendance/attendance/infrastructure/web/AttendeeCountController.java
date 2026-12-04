package com.attendance.attendance.infrastructure.web;

import java.util.Map;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.attendance.attendance.api.CountAttendeesUseCase;
import com.attendance.identity.api.CurrentUser;
import com.attendance.identity.api.GetCurrentUserUseCase;
import com.attendance.session.api.CheckSessionOwnershipUseCase;

/**
 * <h2>Propósito</h2>
 * Contador de asistentes que consulta la pantalla de proyección del instructor.
 *
 * <h2>Responsabilidad SOLID</h2>
 * S: separado del flujo del participante ({@code AttendanceController}). La autorización es explícita
 * ({@code CheckSessionOwnershipUseCase}), no un efecto lateral de otro caso de uso.<br>
 *
 * <h2>Entradas / salidas</h2>
 * <ul>
 *   <li>{@code GET /instructor/sessions/{id}/count} → JSON {@code {count}}; 404 si la sesión no
 *       existe o es de otro instructor.</li>
 * </ul>
 *
 * <h2>Depende de</h2>
 * <ul>
 *   <li>{@code identity.api.GetCurrentUserUseCase}</li>
 *   <li>{@code session.api.CheckSessionOwnershipUseCase}</li>
 *   <li>api de attendance</li>
 * </ul>
 */
@RestController
public class AttendeeCountController {

    private final GetCurrentUserUseCase getCurrentUser;
    private final CheckSessionOwnershipUseCase sessionOwnership;
    private final CountAttendeesUseCase countAttendees;

    public AttendeeCountController(GetCurrentUserUseCase getCurrentUser,
            CheckSessionOwnershipUseCase sessionOwnership, CountAttendeesUseCase countAttendees) {
        this.getCurrentUser = getCurrentUser;
        this.sessionOwnership = sessionOwnership;
        this.countAttendees = countAttendees;
    }

    @GetMapping("/instructor/sessions/{id}/count")
    public ResponseEntity<Map<String, Long>> count(@PathVariable long id) {
        // SECURITY: solo el instructor dueño de la sesión ve cuántos asistieron (404, no 403, para no
        // revelar qué ids existen).
        if (!sessionOwnership.isOwner(id, currentEmail())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(Map.of("count", countAttendees.countBySession(id)));
    }

    private String currentEmail() {
        return getCurrentUser.currentUser().map(CurrentUser::email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }
}
