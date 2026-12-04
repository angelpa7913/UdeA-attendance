package com.attendance.session.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.attendance.enrollment.api.CourseSummary;
import com.attendance.session.api.StartSessionResult;
import com.attendance.session.application.port.out.SessionRepository;
import com.attendance.session.domain.ClassSession;
import com.attendance.shared.config.AttendanceProperties;

/**
 * <h2>Propósito</h2>
 * Escenarios de {@code StartSessionService}, en especial la sesión olvidada: si la sesión "abierta"
 * del curso ya venció, se guarda como cerrada y se abre una nueva en vez de reutilizarla.
 */
class StartSessionServiceTest {

    private static final long COURSE_ID = 9L;
    private static final String INSTRUCTOR = "profe@x.com";
    private static final Instant NOW = Instant.ofEpochSecond(100_000);
    private static final int MAX_MINUTES = 240;
    private static final AttendanceProperties PROPERTIES = new AttendanceProperties("Institución",
            List.of("x.com"), new AttendanceProperties.Qr(20, 1, 120, 480), List.of(),
            new AttendanceProperties.Session(MAX_MINUTES), ZoneOffset.UTC);

    private final InMemorySessions sessions = new InMemorySessions();
    private final StartSessionService service = new StartSessionService(
            email -> List.of(new CourseSummary(COURSE_ID, "MAT-101", "01", "Cálculo", INSTRUCTOR)),
            sessions, () -> "secreto-nuevo", PROPERTIES, Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void reusesOpenSessionThatHasNotExpired() {
        sessions.save(openedAt(NOW.minus(Duration.ofMinutes(30)), 1L));

        assertThat(service.start(COURSE_ID, INSTRUCTOR)).isEqualTo(new StartSessionResult.AlreadyOpen(1L));
    }

    @Test
    void closesForgottenSessionAtExpiryAndStartsANewOne() {
        final Instant openedAt = NOW.minus(Duration.ofDays(3));
        sessions.save(openedAt(openedAt, 1L));

        final StartSessionResult result = service.start(COURSE_ID, INSTRUCTOR);

        assertThat(result).isEqualTo(new StartSessionResult.Started(2L));
        assertThat(sessions.byId(1L).closedAt()).contains(openedAt.plus(Duration.ofMinutes(MAX_MINUTES)));
        assertThat(sessions.byId(2L).isOpen()).isTrue();
    }

    @Test
    void rejectsInstructorWhoDoesNotOwnTheCourse() {
        final StartSessionService otherCourse = new StartSessionService(email -> List.of(), sessions,
                () -> "secreto", PROPERTIES, Clock.fixed(NOW, ZoneOffset.UTC));

        assertThat(otherCourse.start(COURSE_ID, INSTRUCTOR)).isInstanceOf(StartSessionResult.NotCourseOwner.class);
    }

    private static ClassSession openedAt(Instant openedAt, long id) {
        return ClassSession.restore(id, COURSE_ID, INSTRUCTOR, "secreto", openedAt, null);
    }

    /** Repositorio en memoria: asigna ids crecientes a las sesiones nuevas, como la base de datos. */
    private static final class InMemorySessions implements SessionRepository {

        private final List<ClassSession> stored = new ArrayList<>();

        @Override
        public ClassSession save(ClassSession session) {
            final ClassSession withId = session.id().isPresent() ? session : ClassSession.restore(
                    stored.size() + 1L, session.courseId(), session.instructorEmail(), session.secret(),
                    session.openedAt(), session.closedAt().orElse(null));
            stored.removeIf(existing -> existing.id().equals(withId.id()));
            stored.add(withId);
            return withId;
        }

        @Override
        public Optional<ClassSession> findById(long id) {
            return stored.stream().filter(session -> session.id().equals(Optional.of(id))).findFirst();
        }

        @Override
        public Optional<ClassSession> findOpenByCourse(long courseId) {
            return stored.stream().filter(s -> s.courseId() == courseId && s.isOpen()).findFirst();
        }

        @Override
        public void lockCourse(long courseId) {
            // En memoria no hay concurrencia que serializar.
        }

        ClassSession byId(long id) {
            return findById(id).orElseThrow();
        }
    }
}
