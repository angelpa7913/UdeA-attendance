package com.attendance.session.application;

import java.time.Clock;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.attendance.enrollment.api.CheckInstructorUseCase;
import com.attendance.session.api.StartSessionResult;
import com.attendance.session.api.StartSessionUseCase;
import com.attendance.session.application.port.out.SecretGenerator;
import com.attendance.session.application.port.out.SessionRepository;
import com.attendance.session.domain.ClassSession;
import com.attendance.session.domain.SessionPolicy;

@Service
public class StartSessionService implements StartSessionUseCase {

    private static final Logger LOG = LoggerFactory.getLogger(StartSessionService.class);

    private final CheckInstructorUseCase checkInstructor;
    private final SessionRepository sessionRepository;
    private final SecretGenerator secretGenerator;
    private final SessionPolicy sessionPolicy;
    private final Clock clock;

    public StartSessionService(CheckInstructorUseCase checkInstructor, SessionRepository sessionRepository,
            SecretGenerator secretGenerator, SessionPolicy sessionPolicy, Clock clock) {
        this.checkInstructor = checkInstructor;
        this.sessionRepository = sessionRepository;
        this.secretGenerator = secretGenerator;
        this.sessionPolicy = sessionPolicy;
        this.clock = clock;
    }

    @Override
    public StartSessionResult start(long courseId, String instructorEmail) {
        if (!checkInstructor.teaches(instructorEmail, courseId)) {
            LOG.warn("Apertura de sesión rechazada: el curso {} no es del instructor que lo pidió", courseId);
            return new StartSessionResult.NotCourseOwner();
        }
        return openSessionId(courseId)
                .<StartSessionResult>map(StartSessionResult.AlreadyOpen::new)
                .orElseGet(() -> open(courseId, instructorEmail));
    }

    private Optional<Long> openSessionId(long courseId) {
        return sessionRepository.findOpenByCourse(courseId)
                .flatMap(this::closeIfExpired)
                .flatMap(ClassSession::id);
    }

    private StartSessionResult open(long courseId, String instructorEmail) {
        final ClassSession session =
                ClassSession.open(courseId, instructorEmail, secretGenerator.newSecret(), clock.instant());
        final Optional<Long> sessionId = sessionRepository.saveNewOpen(session).flatMap(ClassSession::id);
        if (sessionId.isPresent()) {
            LOG.info("Sesión {} abierta para el curso {}", sessionId.get(), courseId);
            return new StartSessionResult.Started(sessionId.get());
        }
        return new StartSessionResult.AlreadyOpen(openSessionId(courseId).orElseThrow(() ->
                new IllegalStateException("El curso " + courseId + " tenía una sesión abierta que ya no está")));
    }

    private Optional<ClassSession> closeIfExpired(ClassSession session) {
        if (sessionPolicy.isOpen(session, clock.instant())) {
            return Optional.of(session);
        }
        sessionRepository.save(sessionPolicy.close(session, clock.instant()));
        return Optional.empty();
    }
}
