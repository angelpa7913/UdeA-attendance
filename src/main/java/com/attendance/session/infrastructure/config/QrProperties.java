package com.attendance.session.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

/**
 * <h2>Propósito</h2>
 * Configuración del QR rotativo ({@code attendance.qr.*}) que usa el módulo {@code session}.
 * {@code attendance.qr.login-grace-seconds} lo lee el módulo {@code attendance} ({@code CheckInProperties}).
 *
 * @param windowSeconds    cada cuántos segundos cambia el QR
 * @param toleranceWindows ventanas anteriores aceptadas (latencia al escanear)
 * @param imageSize        lado en píxeles de la imagen del QR
 */
@ConfigurationProperties(prefix = "attendance.qr")
@Validated
public record QrProperties(@Positive int windowSeconds, @PositiveOrZero int toleranceWindows,
        @Positive int imageSize) {
}
