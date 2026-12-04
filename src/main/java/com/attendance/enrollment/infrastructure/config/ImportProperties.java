package com.attendance.enrollment.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.util.unit.DataSize;

/**
 * <h2>Propósito</h2>
 * Configuración de la importación de inscritos ({@code attendance.import.*}), propia del módulo {@code enrollment}.
 *
 * <h2>Por qué no basta con {@code spring.servlet.multipart.max-file-size}</h2>
 * Si el servidor rechaza el archivo, tampoco lee el token CSRF que viaja en el mismo formulario, y el
 * instructor ve un 403 sin explicación. Por eso el límite del servidor es más holgado y este, el real,
 * lo comprueba {@code CourseController} con un mensaje claro.
 *
 * @param maxFileSize tamaño máximo del archivo de inscritos (por defecto 1 MB)
 */
@ConfigurationProperties(prefix = "attendance.import")
public record ImportProperties(@DefaultValue("1MB") DataSize maxFileSize) {
}
