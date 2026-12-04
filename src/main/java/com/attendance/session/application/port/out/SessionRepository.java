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
 *   <li>{@code Optional<ClassSession> saveNewOpen(ClassSession s)}: vacío si el curso ya tenía una
 *       sesión abierta (la base lo garantiza aunque dos peticiones lleguen a la vez).</li>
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
     * Guarda una sesión nueva y abierta. Vacío si el curso ya tiene otra abierta: la base lo impide con
     * una restricción única, así dos peticiones simultáneas no pueden abrir dos sesiones.
     */
    Optional<ClassSession> saveNewOpen(ClassSession session);
}
