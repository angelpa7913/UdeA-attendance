package com.attendance.shared.config;

import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

/**
 * <h2>Propósito</h2>
 * Configuración transversal (prefijo {@code attendance} en {@code application.yml}): lo que usan
 * varios módulos. Lo propio de cada módulo vive en su {@code infrastructure/config}
 * ({@code attendance.session.*} y {@code attendance.qr.*} en {@code session}, {@code login-grace-seconds}
 * en {@code attendance}, {@code instructor-emails} y {@code login.*} en {@code identity}).
 *
 * <h2>Responsabilidad SOLID</h2>
 * S: solo transporta configuración, no la interpreta.<br>
 * O: un módulo nuevo con parámetros propios define su propio {@code @ConfigurationProperties}; no edita este.
 *
 * <h2>Entradas / salidas</h2>
 * Entrada: propiedades {@code attendance.*} que Spring enlaza al arrancar.
 * Salida:
 * <ul>
 *   <li>{@code String institutionName()}</li>
 *   <li>{@code List<String> allowedEmailDomains()}</li>
 *   <li>{@code ZoneId timeZone()}: zona en la que se muestran las horas al usuario (reporte y pantalla
 *       del participante). Opcional: si falta, UTC. En la base de datos todo se guarda en UTC.</li>
 * </ul>
 *
 * <h2>Depende de</h2>
 * Spring Boot (enlace de propiedades) y Jakarta Validation. Ningún módulo.
 * Solo la infraestructura lo recibe; {@code application} recibe los valores de {@code shared.domain}
 * que publica {@code InstitutionConfig} (lo verifica {@code ArchitectureTest}).
 */
@ConfigurationProperties(prefix = "attendance")
@Validated
public record AttendanceProperties(
        @NotBlank String institutionName,
        @NotEmpty List<@NotBlank String> allowedEmailDomains,
        ZoneId timeZone) {

    public AttendanceProperties {
        // Si falta la lista se deja en null para que @NotEmpty dé un mensaje claro al arrancar.
        if (allowedEmailDomains != null) {
            allowedEmailDomains = allowedEmailDomains.stream()
                    .map(domain -> domain == null ? "" : domain.strip().toLowerCase(Locale.ROOT))
                    .toList();
        }
        timeZone = timeZone == null ? ZoneOffset.UTC : timeZone;
    }
}
