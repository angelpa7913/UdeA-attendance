package com.attendance.session.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.Positive;

/**
 * <h2>Propósito</h2>
 * Configuración de las sesiones de asistencia ({@code attendance.session.*}), propia del módulo {@code session}.
 *
 * @param maxDurationMinutes una sesión abierta se considera cerrada pasado este tiempo desde que se abrió
 */
@ConfigurationProperties(prefix = "attendance.session")
@Validated
public record SessionProperties(@Positive int maxDurationMinutes) {
}
