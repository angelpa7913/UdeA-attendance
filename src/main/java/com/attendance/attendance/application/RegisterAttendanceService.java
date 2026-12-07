package com.attendance.attendance.application;

import java.time.Clock;
import java.time.Instant;

import org.springframework.stereotype.Service;

import com.attendance.attendance.api.RegisterAttendanceUseCase;
import com.attendance.attendance.api.RegistrationResult;
import com.attendance.attendance.application.port.out.AttendanceRepository;
import com.attendance.attendance.domain.AttendanceRecord;
import com.attendance.attendance.domain.CheckInPolicy;
import com.attendance.enrollment.api.CheckEnrollmentUseCase;
import com.attendance.session.api.ValidateTokenUseCase;
import com.attendance.session.api.ValidatedSession;

@Service
public class RegisterAttendanceService implements RegisterAttendanceUseCase {

    private final ValidateTokenUseCase validateToken;
    private final CheckEnrollmentUseCase checkEnrollment;
    private final AttendanceRepository attendanceRepository;
    private final CheckInPolicy checkInPolicy;
    private final Clock clock;

    public RegisterAttendanceService(ValidateTokenUseCase validateToken, CheckEnrollmentUseCase checkEnrollment,
            AttendanceRepository attendanceRepository, CheckInPolicy checkInPolicy, Clock clock) {
        this.validateToken = validateToken;
        this.checkEnrollment = checkEnrollment;
        this.attendanceRepository = attendanceRepository;
        this.checkInPolicy = checkInPolicy;
        this.clock = clock;
    }

    @Override
    public RegistrationResult register(String rawToken, String participantEmail, Instant scannedAt) {
        if (!checkInPolicy.accepts(scannedAt, clock.instant())) {
            return new RegistrationResult.InvalidToken();
        }
        return validateToken.validateAt(rawToken, scannedAt)
                .map(session -> registerIn(session, participantEmail))
                .orElseGet(RegistrationResult.InvalidToken::new);
    }

    private RegistrationResult registerIn(ValidatedSession session, String participantEmail) {
        if (!session.open()) {
            return new RegistrationResult.SessionClosed();
        }
        return checkEnrollment.findParticipantId(participantEmail, session.courseId())
                .map(participantId -> registerParticipant(session.sessionId(), participantId))
                .orElseGet(RegistrationResult.NotEnrolled::new);
    }

    private RegistrationResult registerParticipant(long sessionId, long participantId) {
        if (attendanceRepository.exists(sessionId, participantId)) {
            return new RegistrationResult.AlreadyRegistered();
        }
        return save(sessionId, participantId);
    }

    private RegistrationResult save(long sessionId, long participantId) {
        final Instant now = clock.instant();
        final boolean saved = attendanceRepository.save(new AttendanceRecord(sessionId, participantId, now));
        return saved ? new RegistrationResult.Registered(sessionId, now) : new RegistrationResult.AlreadyRegistered();
    }
}
