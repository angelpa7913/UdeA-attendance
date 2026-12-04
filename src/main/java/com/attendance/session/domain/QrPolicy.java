package com.attendance.session.domain;

import java.time.Instant;

/**
 * <h2>Propósito</h2>
 * Reglas del QR rotativo: cada cuántos segundos cambia y cuántas ventanas anteriores se aceptan.
 *
 * <h2>Responsabilidad SOLID</h2>
 * S: un solo lugar decide la ventana actual y la tolerancia; los servicios no leen la configuración.
 *
 * <h2>Entradas / salidas</h2>
 * <ul>
 *   <li>Entrada: {@code windowSeconds} (positivo) y {@code toleranceWindows} (cero o más).</li>
 *   <li>Salida: la ventana de un instante, su fin y si un token de cierta ventana se acepta.</li>
 * </ul>
 */
public record QrPolicy(long windowSeconds, int toleranceWindows) {

    public QrPolicy {
        if (windowSeconds <= 0) {
            throw new IllegalArgumentException("La duración de la ventana debe ser positiva");
        }
        if (toleranceWindows < 0) {
            throw new IllegalArgumentException("La tolerancia no puede ser negativa");
        }
    }

    public TimeWindow windowAt(Instant instant) {
        return TimeWindow.of(instant, windowSeconds);
    }

    public Instant endOf(TimeWindow window) {
        return window.end(windowSeconds);
    }

    /** ¿Un token de la ventana {@code tokenWindow} sirve si se escaneó en {@code scannedAt}? */
    public boolean accepts(long tokenWindow, Instant scannedAt) {
        return new TimeWindow(tokenWindow).isWithinTolerance(windowAt(scannedAt), toleranceWindows);
    }
}
