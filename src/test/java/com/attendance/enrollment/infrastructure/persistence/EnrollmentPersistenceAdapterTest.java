package com.attendance.enrollment.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;

import com.attendance.enrollment.domain.Course;
import com.attendance.enrollment.domain.Enrollment;
import com.attendance.enrollment.domain.Participant;

/**
 * <h2>Propósito</h2>
 * {@code EnrollmentPersistenceAdapter} contra una base real (H2 con las migraciones de Flyway): casos
 * borde que la prueba de punta a punta no toca, como listas de más de 1000 valores o inscripciones repetidas.
 */
@DataJpaTest
@Import(EnrollmentPersistenceAdapter.class)
class EnrollmentPersistenceAdapterTest {

    private static final String INSTRUCTOR = "profe@example.com";

    @Autowired
    private EnrollmentPersistenceAdapter adapter;

    @Test
    void enrollAllSkipsExistingEnrollmentsAndCountsOnlyNewOnes() {
        final Course course = adapter.saveCourse(Course.create("MAT-101", "01", "Cálculo", INSTRUCTOR));
        final Participant ana = adapter.saveParticipant(Participant.create("ana@example.com", "Ana", null));
        final Participant bruno = adapter.saveParticipant(Participant.create("bruno@example.com", "Bruno", null));
        final long courseId = course.id().orElseThrow();

        assertThat(adapter.enrollAll(List.of(new Enrollment(ana.id().orElseThrow(), courseId)))).isEqualTo(1);
        assertThat(adapter.enrollAll(List.of(new Enrollment(ana.id().orElseThrow(), courseId),
                new Enrollment(bruno.id().orElseThrow(), courseId)))).isEqualTo(1);
        assertThat(adapter.findParticipantIdEnrolled("bruno@example.com", courseId)).isEqualTo(bruno.id());
    }

    @Test
    void lookupsWithMoreThanOneThousandValuesAreSplitIntoChunks() {
        final List<String> emails = IntStream.rangeClosed(1, 1001)
                .mapToObj(n -> "persona" + n + "@example.com")
                .toList();
        emails.forEach(email -> adapter.saveParticipant(Participant.create(email, "Persona", null)));

        assertThat(adapter.findParticipantsByEmails(emails)).hasSize(1001);
    }

    @Test
    void instructorOwnershipChecksDoNotMixCourses() {
        final long mine = adapter.saveCourse(Course.create("FIS-201", "02", "Física", INSTRUCTOR)).id().orElseThrow();
        final long other = adapter.saveCourse(Course.create("QUI-301", "01", "Química", "otra@example.com"))
                .id().orElseThrow();

        assertThat(adapter.isInstructorOf(INSTRUCTOR, mine)).isTrue();
        assertThat(adapter.isInstructorOf(INSTRUCTOR, other)).isFalse();
        assertThat(adapter.hasCourses(INSTRUCTOR)).isTrue();
        assertThat(adapter.hasCourses("nadie@example.com")).isFalse();
    }
}
