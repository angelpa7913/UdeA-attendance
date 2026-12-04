package com.attendance.attendance.infrastructure.web;

/**
 * <h2>Propósito</h2>
 * Estados que muestra {@code attend/result.html}. La plantilla compara contra estas constantes
 * ({@code T(...CheckInStatus).REGISTERED}), así un nombre mal escrito falla al renderizar (y en las
 * pruebas) en vez de dejar la página en blanco.
 */
public enum CheckInStatus {
    REGISTERED,
    ALREADY_REGISTERED,
    INVALID_TOKEN,
    SESSION_CLOSED,
    NOT_ENROLLED
}
