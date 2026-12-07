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
import com.attendance.session.api.CheckSessionOwnershipUseCase;

@RestController
public class AttendeeCountController {

    private final CheckSessionOwnershipUseCase sessionOwnership;
    private final CountAttendeesUseCase countAttendees;

    public AttendeeCountController(CheckSessionOwnershipUseCase sessionOwnership,
            CountAttendeesUseCase countAttendees) {
        this.sessionOwnership = sessionOwnership;
        this.countAttendees = countAttendees;
    }

    @GetMapping("/instructor/sessions/{id}/count")
    public ResponseEntity<Map<String, Long>> count(@PathVariable long id, CurrentUser user) {
        if (!sessionOwnership.isOwner(id, user.email())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(Map.of("count", countAttendees.countBySession(id)));
    }
}
