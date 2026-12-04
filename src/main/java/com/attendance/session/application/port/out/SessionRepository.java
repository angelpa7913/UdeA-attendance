package com.attendance.session.application.port.out;

import java.util.Optional;

import com.attendance.session.domain.ClassSession;

/**
 * <h2>Propósito</h2>
 * Puerto de salida: persistencia de sesiones.
 *
 * <h2>Responsabilidad SOLID</h2>
 * I: solo lo necesario. L: JPA y memoria intercambiables.<br>
 *
 * <h2>Entradas / salidas</h2>
 * <ul>
 *   <li>{@code ClassSession save(ClassSession s)} (devuelve con id)</li>
 *   <li>{@code Optional<ClassSession> findById(long id)}</li>
 *   <li>{@code Optional<ClassSession> findOpenByCourse(long courseId)}</li>
 *   <li>{@code void lockCourse(long courseId)}: dentro de una transacción, hace esperar a cualquier otra
 *       apertura de sesión del mismo curso hasta que esta termine.</li>
 * </ul>
 *
 * <h2>Depende de</h2>
 * <ul>
 *   <li>{@code ClassSession}</li>
 * </ul>
 */
public interface SessionRepository {

    ClassSession save(ClassSession session);

    Optional<ClassSession> findById(long id);

    Optional<ClassSession> findOpenByCourse(long courseId);

    /**
     * Serializa la apertura de sesiones de un curso: bloquea hasta el fin de la transacción, de modo que
     * dos peticiones simultáneas no puedan abrir dos sesiones. Exige una transacción activa.
     */
    void lockCourse(long courseId);
}
