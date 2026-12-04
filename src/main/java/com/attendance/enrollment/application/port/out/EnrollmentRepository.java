package com.attendance.enrollment.application.port.out;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import com.attendance.enrollment.domain.Course;
import com.attendance.enrollment.domain.Enrollment;
import com.attendance.enrollment.domain.Participant;

/**
 * <h2>Propósito</h2>
 * Puerto de salida: persistencia de participantes, cursos e inscripciones.
 *
 * <h2>Responsabilidad SOLID</h2>
 * I: solo lo que los servicios usan. D: los servicios no saben si es JPA o memoria.<br>
 * L: el adaptador JPA y uno en memoria (pruebas) deben comportarse igual.<br>
 *
 * <h2>Entradas / salidas</h2>
 * <ul>
 *   <li>Consultas: {@code findParticipantIdEnrolled}, {@code findCoursesByInstructor}, {@code hasCourses}.</li>
 *   <li>Importación por lotes: {@code findCoursesByCodes} y {@code findParticipantsByEmails} cargan de una
 *       vez lo que ya existe; {@code saveCourse}/{@code saveParticipant} guardan lo nuevo;
 *       {@code enrollAll} inscribe y devuelve cuántas inscripciones eran nuevas.</li>
 *   <li>Una carrera con otra importación simultánea termina en
 *       {@code org.springframework.dao.DataIntegrityViolationException} (restricciones UNIQUE/PK).</li>
 * </ul>
 *
 * <h2>Depende de</h2>
 * <ul>
 *   <li>{@code Participant}, {@code Course}, {@code Enrollment} (domain)</li>
 * </ul>
 */
public interface EnrollmentRepository {

    Optional<Long> findParticipantIdEnrolled(String email, long courseId);

    List<Course> findCoursesByInstructor(String email);

    /** ¿El correo es instructor de al menos un curso? Sin cargar los cursos. */
    boolean hasCourses(String instructorEmail);

    /** Cursos cuyo código está en la lista (de cualquier grupo). */
    List<Course> findCoursesByCodes(Collection<String> codes);

    /** Participantes cuyo correo (normalizado) está en la lista. */
    List<Participant> findParticipantsByEmails(Collection<String> emails);

    Course saveCourse(Course course);

    Participant saveParticipant(Participant participant);

    /** Guarda las inscripciones que no existían y devuelve cuántas eran nuevas. */
    int enrollAll(Collection<Enrollment> enrollments);
}
