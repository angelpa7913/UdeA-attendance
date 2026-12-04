package com.attendance.enrollment.application.port.out;

import java.util.List;
import java.util.Optional;

import com.attendance.enrollment.domain.Course;

/**
 * <h2>Propósito</h2>
 * Puerto de salida: consultas de solo lectura sobre cursos e inscripciones.
 *
 * <h2>Responsabilidad SOLID</h2>
 * I: separado de la importación ({@code EnrollmentImportRepository}); cada servicio de consulta usa
 * uno o dos métodos y su doble de prueba no implementa nada de la importación.<br>
 * L: el adaptador JPA y uno en memoria (pruebas) deben comportarse igual.
 *
 * <h2>Entradas / salidas</h2>
 * <ul>
 *   <li>Todos los correos llegan ya normalizados.</li>
 * </ul>
 */
public interface EnrollmentQueries {

    Optional<Long> findParticipantIdEnrolled(String email, long courseId);

    List<Course> findCoursesByInstructor(String email);

    /** ¿El correo es instructor de al menos un curso? Sin cargar los cursos. */
    boolean hasCourses(String instructorEmail);

    /** ¿El correo es el instructor del curso? Sin cargar el curso. */
    boolean isInstructorOf(String instructorEmail, long courseId);
}
