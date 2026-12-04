package com.attendance.session.api;

/**
 * <h2>Propósito</h2>
 * Puerto de entrada: ¿la sesión existe y es del instructor?
 *
 * <h2>Responsabilidad SOLID</h2>
 * S/I: una pregunta de autorización, explícita. La usan otros módulos (por ejemplo, el contador de
 * asistentes de attendance) sin depender de cómo se generan los tokens. No exige que la sesión siga
 * abierta: el instructor puede consultar su sesión aunque ya haya terminado.
 *
 * <h2>Entradas / salidas</h2>
 * <ul>
 *   <li>Entrada: {@code long sessionId}, {@code String instructorEmail}.</li>
 *   <li>Salida: {@code boolean}.</li>
 * </ul>
 */
public interface CheckSessionOwnershipUseCase {

    boolean isOwner(long sessionId, String instructorEmail);
}
