package com.attendance.enrollment.api;

/**
 * <h2>Propósito</h2>
 * Puerto de entrada: preguntas de autorización sobre instructores. ¿El correo es instructor de algún
 * curso (para calcular el rol al iniciar sesión)? ¿Es el instructor de este curso?
 *
 * <h2>Responsabilidad SOLID</h2>
 * S/I: solo preguntas de sí o no. Ninguna carga los cursos: son un {@code EXISTS}.
 *
 * <h2>Entradas / salidas</h2>
 * <ul>
 *   <li>Entrada: correo (se normaliza) y, en {@code teaches}, el id del curso.</li>
 *   <li>Salida: {@code boolean}.</li>
 * </ul>
 */
public interface CheckInstructorUseCase {

    boolean hasCourses(String instructorEmail);

    /** ¿El correo es el instructor del curso {@code courseId}? */
    boolean teaches(String instructorEmail, long courseId);
}
