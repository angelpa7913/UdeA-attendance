package com.attendance.enrollment.application;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.attendance.enrollment.application.port.out.EnrollmentImportRepository;
import com.attendance.enrollment.application.port.out.EnrollmentRow;
import com.attendance.enrollment.domain.Course;
import com.attendance.enrollment.domain.Enrollment;
import com.attendance.enrollment.domain.Participant;
import com.attendance.shared.domain.EmailAddress;

/**
 * <h2>Propósito</h2>
 * Estado de una importación: los cursos y participantes del archivo que ya existen se cargan con dos
 * consultas al empezar; los nuevos se guardan la primera vez que aparecen y se reutilizan en las filas
 * siguientes. Así la importación no hace varias consultas por fila.
 *
 * <h2>Responsabilidad SOLID</h2>
 * S: resuelve el curso y el participante de cada fila; no valida ni cuenta.
 *
 * <h2>Entradas / salidas</h2>
 * <ul>
 *   <li>Entrada: filas ya validadas y el correo del instructor que importa.</li>
 *   <li>Salida: la {@code Enrollment} de cada fila, o vacío si el curso es de otro instructor.</li>
 * </ul>
 */
final class ImportBatch {

    private final EnrollmentImportRepository repository;
    private final String instructorEmail;
    private final Map<CourseKey, Course> courses;
    private final Map<String, Participant> participants;

    private ImportBatch(EnrollmentImportRepository repository, String instructorEmail, Map<CourseKey, Course> courses,
            Map<String, Participant> participants) {
        this.repository = repository;
        this.instructorEmail = instructorEmail;
        this.courses = courses;
        this.participants = participants;
    }

    static ImportBatch load(EnrollmentImportRepository repository, List<EnrollmentRow> validRows, String instructorEmail) {
        final List<String> codes = validRows.stream().map(row -> row.courseCode().strip()).distinct().toList();
        final List<String> emails = validRows.stream().map(row -> EmailAddress.normalize(row.participantEmail()))
                .distinct().toList();
        final Map<CourseKey, Course> courses = repository.findCoursesByCodes(codes).stream()
                .collect(Collectors.toMap(CourseKey::of, Function.identity(), (first, second) -> first, HashMap::new));
        final Map<String, Participant> participants = repository.findParticipantsByEmails(emails).stream()
                .collect(Collectors.toMap(Participant::email, Function.identity(), (first, second) -> first,
                        HashMap::new));
        return new ImportBatch(repository, instructorEmail, courses, participants);
    }

    Optional<Enrollment> enrollmentFor(EnrollmentRow row) {
        // SECURITY: el instructor es quien importa; la fila nunca lo decide.
        final Course course = courses.computeIfAbsent(CourseKey.of(row), key -> repository.saveCourse(
                Course.create(row.courseCode(), row.courseGroup(), row.courseName(), instructorEmail)));
        // SECURITY: nadie puede inscribir personas en el curso de otro instructor.
        if (!course.isInstructedBy(instructorEmail)) {
            return Optional.empty();
        }
        final Participant participant = participants.computeIfAbsent(EmailAddress.normalize(row.participantEmail()),
                email -> repository.saveParticipant(
                        Participant.create(row.participantEmail(), row.participantName(), row.externalId())));
        return Optional.of(new Enrollment(participant.id().orElseThrow(), course.id().orElseThrow()));
    }

    /** Clave natural del curso: código + grupo (UNIQUE en la tabla), sin espacios a los lados. */
    private record CourseKey(String code, String group) {

        static CourseKey of(Course course) {
            return new CourseKey(course.code(), course.group());
        }

        static CourseKey of(EnrollmentRow row) {
            return new CourseKey(row.courseCode().strip(), row.courseGroup().strip());
        }
    }
}
