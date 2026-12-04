package com.attendance.attendance.api;

import java.time.Instant;

/**
 * <h2>Propósito</h2>
 * Resultado de preparar un check-in tras escanear el QR: listo para confirmar o rechazado.
 *
 * <h2>Entradas / salidas</h2>
 * <ul>
 *   <li>{@code Ready(scannedAt)}: QR válido y sesión abierta; {@code scannedAt} lo fija el servidor y es
 *       el instante con el que se validará el registro al confirmar.</li>
 *   <li>{@code Rejected(reason)}: {@code InvalidToken} o {@code SessionClosed}, para mostrarlo tal cual.</li>
 * </ul>
 */
public sealed interface CheckInPreparation {

    record Ready(Instant scannedAt) implements CheckInPreparation {
    }

    record Rejected(RegistrationResult reason) implements CheckInPreparation {
    }
}
