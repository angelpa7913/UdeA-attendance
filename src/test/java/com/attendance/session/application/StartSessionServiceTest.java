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

import com.attendance.enrollment.api.CheckInstructorUseCase;
import com.attendance.session.api.StartSessionResult;
import com.attendance.session.application.port.out.SessionRepository;
import com.attendance.session.domain.ClassSession;
import com.attendance.session.domain.SessionPolicy;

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
    private static final SessionPolicy SESSION_POLICY = new SessionPolicy(Duration.ofMinutes(MAX_MINUTES));

    private final InMemorySessions sessions = new InMemorySessions();
    private final StartSessionService service = service(true);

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
        assertThat(service(false).start(COURSE_ID, INSTRUCTOR)).isInstanceOf(StartSessionResult.NotCourseOwner.class);
    }

    @Test
    void doubleClickThatLosesTheRaceReturnsTheWinnersSession() {
        // La otra petición insertó su sesión entre nuestra búsqueda y nuestra inserción.
        sessions.save(openedAt(NOW, 1L));
        sessions.hideOpenSessionOnce();

        assertThat(service.start(COURSE_ID, INSTRUCTOR)).isEqualTo(new StartSessionResult.AlreadyOpen(1L));
        assertThat(sessions.count()).isEqualTo(1);
    }

    private StartSessionService service(boolean ownsCourse) {
        final CheckInstructorUseCase checkInstructor = new CheckInstructorUseCase() {
            @Override
            public boolean hasCourses(String instructorEmail) {
                return ownsCourse;
            }

            @Override
            public boolean teaches(String instructorEmail, long courseId) {
                return ownsCourse && courseId == COURSE_ID && INSTRUCTOR.equals(instructorEmail);
            }
        };
        return new StartSessionService(checkInstructor, sessions, () -> "secreto-nuevo", SESSION_POLICY,
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private static ClassSession openedAt(Instant openedAt, long id) {
        return ClassSession.restore(id, COURSE_ID, INSTRUCTOR, "secreto", openedAt, null);
    }

    /**
     * Repositorio en memoria: asigna ids crecientes a las sesiones nuevas y, como la restricción única
     * de la base, no admite dos sesiones abiertas del mismo curso.
     */
    private static final class InMemorySessions implements SessionRepository {

        private final List<ClassSession> stored = new ArrayList<>();
        private boolean hideOpenOnce;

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
            if (hideOpenOnce) {
                hideOpenOnce = false;
                return Optional.empty();
            }
            return stored.stream().filter(s -> s.courseId() == courseId && s.isOpen()).findFirst();
        }

        @Override
        public Optional<ClassSession> saveNewOpen(ClassSession session) {
            final boolean courseHasOpen = stored.stream()
                    .anyMatch(s -> s.courseId() == session.courseId() && s.isOpen());
            return courseHasOpen ? Optional.empty() : Optional.of(save(session));
        }

        /** Simula que otra petición insertó su sesión justo después de nuestra búsqueda. */
        void hideOpenSessionOnce() {
            hideOpenOnce = true;
        }

        int count() {
            return stored.size();
        }

        ClassSession byId(long id) {
            return findById(id).orElseThrow();
        }
    }
}
