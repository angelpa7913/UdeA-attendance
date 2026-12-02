package com.attendance.attendance.infrastructure.web;

import java.io.Serializable;
import java.time.Instant;

/**
 * <h2>Propósito</h2>
 * Check-in en espera: un participante escaneó un QR válido sin haber iniciado sesión. Se guarda en
 * la sesión HTTP mientras va al login y se consume una sola vez en {@code /attend/confirm}.
 *
 * <h2>Responsabilidad SOLID</h2>
 * S: solo transporta el token y el instante del escaneo entre dos peticiones. Es un detalle web
 * (vive en la sesión HTTP), por eso está en {@code infrastructure.web} y no en el dominio.
 *
 * <h2>Entradas / salidas</h2>
 * <ul>
 *   <li>{@code token}: token crudo tal como llegó en el QR.</li>
 *   <li>{@code scannedAt}: instante en que el servidor lo recibió (del {@code Clock}).</li>
 * </ul>
 *
 * <p>// SECURITY: {@code Serializable} porque la sesión HTTP puede persistirse o replicarse.
 * Nunca se arma a partir de datos del cliente salvo el token, que se vuelve a validar.
 */
record PendingCheckIn(String token, Instant scannedAt) implements Serializable {
}
