package com.attendance.enrollment.api;

/**
 * <h2>Propósito</h2>
 * Puerto de entrada: ¿el correo es instructor de al menos un curso?
 *
 * <h2>Responsabilidad SOLID</h2>
 * S/I: una pregunta. Se consulta en cada petición autenticada (para calcular el rol), por eso no
 * carga los cursos: es un {@code EXISTS}.
 *
 * <h2>Entradas / salidas</h2>
 * <ul>
 *   <li>Entrada: correo normalizado.</li>
 *   <li>Salida: {@code boolean}.</li>
 * </ul>
 */
public interface CheckInstructorUseCase {

    boolean hasCourses(String instructorEmail);
}
