package com.attendance.attendance.api;

import java.time.Instant;

/**
 * <h2>Propósito</h2>
 * Puerto de entrada: registrar la asistencia del usuario que escaneó el QR.
 *
 * <h2>Responsabilidad SOLID</h2>
 * S/I: una operación. Devuelve un resultado tipado, no lanza excepciones en el flujo normal.<br>
 *
 * <h2>Entradas / salidas</h2>
 * <ul>
 *   <li>Entrada: {@code String rawToken}, {@code String participantEmail}, {@code Instant scannedAt}.</li>
 *   <li>Salida: {@code RegistrationResult}.</li>
 * </ul>
 *
 * <h2>Depende de</h2>
 * <ul>
 *   <li>{@code RegistrationResult}</li>
 * </ul>
 */
public interface RegisterAttendanceUseCase {

    /**
     * Registra con un token que el servidor recibió en {@code scannedAt}; entre el escaneo y el registro
     * el participante confirma con un botón (y, si no tenía sesión, inicia sesión). El token se valida
     * contra ese instante, siempre que no hayan pasado más de {@code attendance.qr.login-grace-seconds};
     * si pasaron, el resultado es {@code InvalidToken}.
     *
     * <p>// SECURITY: {@code scannedAt} lo fija el servidor al recibir el token, nunca el cliente.
     */
    RegistrationResult register(String rawToken, String participantEmail, Instant scannedAt);
}
