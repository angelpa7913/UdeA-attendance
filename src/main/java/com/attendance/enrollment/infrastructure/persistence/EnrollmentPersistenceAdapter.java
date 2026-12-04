package com.attendance.enrollment.infrastructure.persistence;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.springframework.stereotype.Component;

import com.attendance.enrollment.application.port.out.EnrollmentImportRepository;
import com.attendance.enrollment.application.port.out.EnrollmentQueries;
import com.attendance.enrollment.domain.Course;
import com.attendance.enrollment.domain.Enrollment;
import com.attendance.enrollment.domain.Participant;

/**
 * <h2>Propósito</h2>
 * Implementa {@code EnrollmentQueries} y {@code EnrollmentImportRepository} con Spring Data.
 *
 * <h2>Responsabilidad SOLID</h2>
 * D/L: adaptador del puerto; intercambiable por uno en memoria.<br>
 *
 * <h2>Entradas / salidas</h2>
 * <ul>
 *   <li>Entrada/salida: las del puerto, siempre en tipos de dominio.</li>
 *   <li>Las consultas {@code IN (...)} se parten en grupos para no superar el límite de parámetros
 *       de la base con archivos grandes.</li>
 * </ul>
 *
 * <h2>Depende de</h2>
 * <ul>
 *   <li>{@code EnrollmentQueries} y {@code EnrollmentImportRepository} (port.out)</li>
 *   <li>Repositorios Spring Data y {@code EnrollmentMapper}</li>
 * </ul>
 */
@Component
public class EnrollmentPersistenceAdapter implements EnrollmentQueries, EnrollmentImportRepository {

    private static final int IN_CLAUSE_CHUNK = 1000;

    private final ParticipantSpringDataRepository participants;
    private final CourseSpringDataRepository courses;
    private final EnrollmentSpringDataRepository enrollments;

    public EnrollmentPersistenceAdapter(ParticipantSpringDataRepository participants,
            CourseSpringDataRepository courses, EnrollmentSpringDataRepository enrollments) {
        this.participants = participants;
        this.courses = courses;
        this.enrollments = enrollments;
    }

    @Override
    public Optional<Long> findParticipantIdEnrolled(String email, long courseId) {
        return enrollments.findParticipantIdEnrolled(email, courseId);
    }

    @Override
    public List<Course> findCoursesByInstructor(String email) {
        return courses.findByInstructorEmail(email).stream().map(EnrollmentMapper::toDomain).toList();
    }

    @Override
    public boolean hasCourses(String instructorEmail) {
        return courses.existsByInstructorEmail(instructorEmail);
    }

    @Override
    public boolean isInstructorOf(String instructorEmail, long courseId) {
        return courses.existsByIdAndInstructorEmail(courseId, instructorEmail);
    }

    @Override
    public List<Course> findCoursesByCodes(Collection<String> codes) {
        return inChunks(codes, courses::findByCodeIn).stream().map(EnrollmentMapper::toDomain).toList();
    }

    @Override
    public List<Participant> findParticipantsByEmails(Collection<String> emails) {
        return inChunks(emails, participants::findByEmailIn).stream().map(EnrollmentMapper::toDomain).toList();
    }

    @Override
    public Course saveCourse(Course course) {
        return EnrollmentMapper.toDomain(courses.save(EnrollmentMapper.toJpa(course)));
    }

    @Override
    public Participant saveParticipant(Participant participant) {
        return EnrollmentMapper.toDomain(participants.save(EnrollmentMapper.toJpa(participant)));
    }

    @Override
    public int enrollAll(Collection<Enrollment> toEnroll) {
        final List<Long> courseIds = toEnroll.stream().map(Enrollment::courseId).distinct().toList();
        final Set<EnrollmentJpaEntity.Key> existing = inChunks(courseIds, enrollments::findByCourseIdIn).stream()
                .map(EnrollmentJpaEntity::getId)
                .collect(Collectors.toSet());
        final List<EnrollmentJpaEntity> created = toEnroll.stream()
                .map(enrollment -> new EnrollmentJpaEntity(enrollment.participantId(), enrollment.courseId()))
                .filter(entity -> !existing.contains(entity.getId()))
                .toList();
        // Flush aquí: un choque con otra importación aparece ya, no al confirmar la transacción.
        enrollments.saveAllAndFlush(created);
        return created.size();
    }

    private static <T, R> List<R> inChunks(Collection<T> values, Function<List<T>, List<R>> query) {
        final List<T> list = List.copyOf(values);
        return IntStream.iterate(0, start -> start < list.size(), start -> start + IN_CLAUSE_CHUNK)
                .mapToObj(start -> query.apply(list.subList(start, Math.min(start + IN_CLAUSE_CHUNK, list.size()))))
                .flatMap(List::stream)
                .toList();
    }
}
