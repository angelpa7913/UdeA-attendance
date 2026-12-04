package com.attendance.enrollment.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;

import org.junit.jupiter.api.Test;

import com.attendance.enrollment.api.ImportSummary;
import com.attendance.enrollment.application.port.out.EnrollmentRepository;
import com.attendance.enrollment.application.port.out.EnrollmentRow;
import com.attendance.enrollment.application.port.out.EnrollmentSource;
import com.attendance.enrollment.domain.Course;
import com.attendance.enrollment.domain.Enrollment;
import com.attendance.enrollment.domain.Participant;
import com.attendance.shared.config.AttendanceProperties;

/**
 * <h2>Propósito</h2>
 * Escenarios de {@code ImportEnrollmentsService}: reglas de propiedad del curso, validación de filas y
 * errores de lectura. Usa una fuente fija y un repositorio en memoria (sin Spring).
 */
class ImportEnrollmentsServiceTest {

    private static final String INSTRUCTOR = "profe@x.com";
    private static final String OTHER_INSTRUCTOR = "otra@x.com";
    private static final AttendanceProperties PROPERTIES = new AttendanceProperties("Institución",
            List.of("x.com"), new AttendanceProperties.Qr(20, 1, 120, 480), List.of(),
            new AttendanceProperties.Session(240), ZoneOffset.UTC);

    private final InMemoryEnrollments repository = new InMemoryEnrollments();

    @Test
    void importsRowsAndCountsAlreadyEnrolledAsSkipped() {
        final ImportSummary first = importRows(row("ana@x.com"), row("bruno@x.com"));
        final ImportSummary second = importRows(row("Ana@X.com"), row("carla@x.com"));
        assertThat(first).isEqualTo(new ImportSummary(2, 0, List.of()));
        assertThat(second).isEqualTo(new ImportSummary(1, 1, List.of()));
        assertThat(repository.courses).hasSize(1);
        assertThat(repository.participants).hasSize(3);
    }

    @Test
    void rejectsRowsForCourseOwnedByAnotherInstructor() {
        repository.saveCourse(Course.create("MAT-101", "01", "Cálculo", OTHER_INSTRUCTOR));
        final ImportSummary summary = importRows(row("ana@x.com"));
        assertThat(summary.errors()).containsExactly("Fila 1: el curso pertenece a otro instructor");
        assertThat(summary.imported()).isZero();
        assertThat(repository.enrollments).isEmpty();
    }

    @Test
    void rejectsEmailFromDomainNotAllowedOrMalformed() {
        final ImportSummary summary = importRows(row("ana@gmail.com"), row("sin-arroba"), row("ana@x.com"));
        assertThat(summary.errors()).containsExactly(
                "Fila 1: correo inválido o de un dominio no permitido",
                "Fila 2: correo inválido o de un dominio no permitido");
        assertThat(summary.imported()).isEqualTo(1);
    }

    @Test
    void rejectsMissingAndTooLongValues() {
        final EnrollmentRow missing = new EnrollmentRow("ana@x.com", "", "", "MAT-101", "01", "Cálculo");
        final EnrollmentRow tooLong = new EnrollmentRow("ana@x.com", "Ana", "", "M".repeat(51), "01", "Cálculo");
        assertThat(importRows(missing, tooLong).errors()).containsExactly(
                "Fila 1: faltan datos obligatorios", "Fila 2: algún valor es demasiado largo");
    }

    @Test
    void neverLetsTheRowChooseTheInstructor() {
        importRows(row("ana@x.com"));
        assertThat(repository.courses).extracting(Course::instructorEmail).containsExactly(INSTRUCTOR);
    }

    @Test
    void reportsUnsupportedSourceType() {
        final ImportEnrollmentsService service =
                new ImportEnrollmentsService(List.of(fixedSource(List.of())), repository, PROPERTIES);
        assertThat(service.importEnrollments("xlsx", emptyStream(), INSTRUCTOR).errors())
                .containsExactly("Tipo de fuente no soportado");
    }

    @Test
    void showsStructureErrorsFromTheSource() {
        final ImportSummary summary = importWith(failingSource(new IllegalArgumentException("faltan las columnas email")));
        assertThat(summary.errors()).containsExactly("No se pudo leer el archivo: faltan las columnas email");
    }

    @Test
    void hidesTechnicalDetailsOfReadFailures() {
        final ImportSummary summary = importWith(failingSource(
                new UncheckedIOException(new IOException("java.io.IOException: Stream closed"))));
        assertThat(summary.errors()).singleElement().asString()
                .startsWith("No se pudo leer el archivo")
                .doesNotContain("Stream closed", "IOException");
    }

    private ImportSummary importRows(EnrollmentRow... rows) {
        return importWith(fixedSource(List.of(rows)));
    }

    private ImportSummary importWith(EnrollmentSource source) {
        return new ImportEnrollmentsService(List.of(source), repository, PROPERTIES)
                .importEnrollments("csv", emptyStream(), INSTRUCTOR);
    }

    private static EnrollmentRow row(String email) {
        return new EnrollmentRow(email, "Nombre", "", "MAT-101", "01", "Cálculo");
    }

    private static InputStream emptyStream() {
        return new ByteArrayInputStream("".getBytes(StandardCharsets.UTF_8));
    }

    private static EnrollmentSource fixedSource(List<EnrollmentRow> rows) {
        return source(() -> rows);
    }

    private static EnrollmentSource failingSource(RuntimeException failure) {
        return source(() -> {
            throw failure;
        });
    }

    private static EnrollmentSource source(Supplier<List<EnrollmentRow>> rows) {
        return new EnrollmentSource() {
            @Override
            public boolean supports(String sourceType) {
                return "csv".equals(sourceType);
            }

            @Override
            public List<EnrollmentRow> read(InputStream data) {
                return rows.get();
            }
        };
    }

    /** Repositorio en memoria: asigna ids crecientes, como la base de datos. */
    private static final class InMemoryEnrollments implements EnrollmentRepository {

        private final List<Course> courses = new ArrayList<>();
        private final List<Participant> participants = new ArrayList<>();
        private final Set<Enrollment> enrollments = new HashSet<>();

        @Override
        public Optional<Long> findParticipantIdEnrolled(String email, long courseId) {
            return Optional.empty();
        }

        @Override
        public List<Course> findCoursesByInstructor(String email) {
            return courses.stream().filter(course -> course.isInstructedBy(email)).toList();
        }

        @Override
        public boolean hasCourses(String instructorEmail) {
            return !findCoursesByInstructor(instructorEmail).isEmpty();
        }

        @Override
        public List<Course> findCoursesByCodes(Collection<String> codes) {
            return courses.stream().filter(course -> codes.contains(course.code())).toList();
        }

        @Override
        public List<Participant> findParticipantsByEmails(Collection<String> emails) {
            return participants.stream().filter(participant -> emails.contains(participant.email())).toList();
        }

        @Override
        public Course saveCourse(Course course) {
            final Course saved = Course.restore(courses.size() + 1L, course.code(), course.group(), course.name(),
                    course.instructorEmail());
            courses.add(saved);
            return saved;
        }

        @Override
        public Participant saveParticipant(Participant participant) {
            final Participant saved = Participant.restore(participants.size() + 1L, participant.email(),
                    participant.fullName(), participant.externalId().orElse(null));
            participants.add(saved);
            return saved;
        }

        @Override
        public int enrollAll(Collection<Enrollment> toEnroll) {
            return (int) toEnroll.stream().filter(enrollments::add).count();
        }
    }
}
