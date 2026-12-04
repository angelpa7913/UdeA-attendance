package com.attendance.enrollment.application.port.out;

import java.util.Collection;
import java.util.List;

import com.attendance.enrollment.domain.Course;
import com.attendance.enrollment.domain.Enrollment;
import com.attendance.enrollment.domain.Participant;

/**
 * <h2>Propósito</h2>
 * Puerto de salida: persistencia por lotes que usa la importación de inscritos.
 *
 * <h2>Responsabilidad SOLID</h2>
 * I: separado de las consultas ({@code EnrollmentQueries}); un cambio en la importación no toca la
 * interfaz que usan los demás servicios.<br>
 * L: el adaptador JPA y uno en memoria (pruebas) deben comportarse igual.
 *
 * <h2>Entradas / salidas</h2>
 * <ul>
 *   <li>{@code findCoursesByCodes} y {@code findParticipantsByEmails} cargan de una vez lo que ya existe;
 *       {@code saveCourse}/{@code saveParticipant} guardan lo nuevo; {@code enrollAll} inscribe y
 *       devuelve cuántas inscripciones eran nuevas.</li>
 *   <li>Una carrera con otra importación simultánea termina en
 *       {@code org.springframework.dao.DataIntegrityViolationException} (restricciones UNIQUE/PK).</li>
 * </ul>
 */
public interface EnrollmentImportRepository {

    /** Cursos cuyo código está en la lista (de cualquier grupo). */
    List<Course> findCoursesByCodes(Collection<String> codes);

    /** Participantes cuyo correo (normalizado) está en la lista. */
    List<Participant> findParticipantsByEmails(Collection<String> emails);

    Course saveCourse(Course course);

    Participant saveParticipant(Participant participant);

    /** Guarda las inscripciones que no existían y devuelve cuántas eran nuevas. */
    int enrollAll(Collection<Enrollment> enrollments);
}
