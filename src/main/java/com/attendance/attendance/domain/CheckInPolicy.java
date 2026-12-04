package com.attendance.attendance.domain;

import java.time.Duration;
import java.time.Instant;

/**
 * <h2>Propósito</h2>
 * Plazo entre el escaneo del QR y la confirmación del registro (incluye el login si hacía falta).
 *
 * <h2>Responsabilidad SOLID</h2>
 * S: una regla pura, sin Spring; el valor llega de {@code attendance.qr.login-grace-seconds}.
 *
 * <h2>Entradas / salidas</h2>
 * <ul>
 *   <li>Entrada: {@code Duration grace} (positiva), el instante del escaneo y el actual.</li>
 *   <li>Salida: {@code boolean accepts(scannedAt, now)}.</li>
 * </ul>
 */
public record CheckInPolicy(Duration grace) {

    public CheckInPolicy {
        if (grace == null || grace.isNegative() || grace.isZero()) {
            throw new IllegalArgumentException("El plazo para confirmar debe ser positivo");
        }
    }

    // SECURITY: acota cuánto puede "estirarse" la vigencia de un token escaneado. Un instante futuro
    // también se rechaza: solo puede venir de un error o de una manipulación.
    public boolean accepts(Instant scannedAt, Instant now) {
        return !scannedAt.isAfter(now) && !scannedAt.isBefore(now.minus(grace));
    }
}
