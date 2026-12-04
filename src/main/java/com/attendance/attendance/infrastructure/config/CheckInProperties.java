package com.attendance.attendance.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.Positive;

/**
 * <h2>Propósito</h2>
 * Configuración del registro que usa el módulo {@code attendance}. Lee la clave de siempre,
 * {@code attendance.qr.login-grace-seconds}; las demás claves de {@code attendance.qr} son de {@code session}.
 *
 * @param loginGraceSeconds plazo entre el escaneo y la confirmación (incluido el login si hacía falta)
 */
@ConfigurationProperties(prefix = "attendance.qr")
@Validated
public record CheckInProperties(@Positive int loginGraceSeconds) {
}
