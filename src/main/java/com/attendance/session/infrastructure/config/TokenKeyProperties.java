package com.attendance.session.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * <h2>Propósito</h2>
 * Clave maestra con la que se derivan las claves de firma del QR ({@code attendance.session.token-key},
 * variable {@code ATTENDANCE_TOKEN_KEY}). Obligatoria: sin ella la aplicación no arranca.
 *
 * <h2>Por qué existe</h2>
 * SECURITY: la base guarda un secreto aleatorio por sesión, pero la clave que firma es
 * {@code HMAC(tokenKey, secreto)}. Quien obtenga una copia de la base (un respaldo filtrado, un acceso
 * de solo lectura) no puede fabricar QR válidos sin esta clave, que solo vive en el servidor.
 * Cambiarla invalida los QR de las sesiones abiertas en ese momento (duran segundos; basta recargar).
 *
 * @param tokenKey al menos 32 caracteres aleatorios (p. ej. {@code openssl rand -base64 32})
 */
@ConfigurationProperties(prefix = "attendance.session")
@Validated
public record TokenKeyProperties(@NotBlank @Size(min = 32) String tokenKey) {
}
