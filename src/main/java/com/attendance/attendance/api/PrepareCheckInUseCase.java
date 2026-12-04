package com.attendance.attendance.api;

/**
 * <h2>Propósito</h2>
 * Puerto de entrada: validar el QR recién escaneado, antes del login y de la confirmación.
 *
 * <h2>Por qué existe</h2>
 * El QR vence en segundos: se valida apenas llega, aunque la persona aún deba iniciar sesión y tocar
 * "Registrar mi asistencia". La regla queda en {@code application} (probada sin la web), no en el controlador.
 *
 * <h2>Entradas / salidas</h2>
 * <ul>
 *   <li>Entrada: el token crudo del QR.</li>
 *   <li>Salida: {@code CheckInPreparation}. Nunca registra nada.</li>
 * </ul>
 */
public interface PrepareCheckInUseCase {

    CheckInPreparation prepare(String rawToken);
}
