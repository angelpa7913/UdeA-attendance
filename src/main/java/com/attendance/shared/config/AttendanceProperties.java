package com.attendance.shared.config;

import java.time.Duration;
import java.util.List;
import java.util.Locale;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

/**
 * <h2>Propósito</h2>
 * Única fuente de los valores configurables del negocio (prefijo {@code attendance} en
 * {@code application.yml}): nombre de la institución, dominios de correo permitidos,
 * duración de la ventana del QR y tolerancia.
 *
 * <h2>Responsabilidad SOLID</h2>
 * S: solo transporta configuración, no la interpreta.
 * O: cambiar de institución = cambiar el YAML, sin tocar código.
 * Elimina números y textos mágicos del resto del proyecto.
 *
 * <h2>Entradas / salidas</h2>
 * Entrada: propiedades {@code attendance.*} que Spring enlaza al arrancar.
 * Salida (sugerida):
 * <ul>
 *   <li>{@code String institutionName()}</li>
 *   <li>{@code List<String> allowedEmailDomains()}</li>
 *   <li>{@code Qr qr()} con {@code int windowSeconds()}, {@code int toleranceWindows()} y
 *       {@code int loginGraceSeconds()}</li>
 *   <li>{@code List<String> instructorEmails()}: opcional. Correos que tienen rol de instructor aunque
 *       aún no tengan cursos (así pueden importar el primero). Nunca es {@code null}.</li>
 *   <li>{@code Session session()} con {@code int maxDurationMinutes()}: duración máxima de una sesión
 *       de asistencia abierta.</li>
 * </ul>
 *
 * <h2>Pasos a implementar</h2>
 * <ol>
 *   <li>Anotar con {@code @ConfigurationProperties(prefix = "attendance")} y {@code @Validated}
 *       (ya se registra gracias a {@code @ConfigurationPropertiesScan}).</li>
 *   <li>Agregar los componentes: {@code @NotBlank institutionName},
 *       {@code @NotEmpty List<String> allowedEmailDomains}, {@code @Valid @NotNull Qr qr}.</li>
 *   <li>Crear un record anidado {@code Qr(@Positive int windowSeconds, @PositiveOrZero int toleranceWindows)}.</li>
 *   <li>Constructor compacto: copiar la lista con {@code List.copyOf} (inmutable) y normalizar
 *       los dominios a minúsculas.</li>
 *   <li>Si falta un valor, la app no debe arrancar (eso lo logra {@code @Validated}).</li>
 * </ol>
 *
 * <h2>Depende de</h2>
 * Spring Boot (enlace de propiedades) y Jakarta Validation. Ningún módulo.
 * Los módulos lo reciben por constructor; el {@code domain} de un módulo NO debe recibirlo
 * (pásale solo los valores que necesita).
 */
@ConfigurationProperties(prefix = "attendance")
@Validated
public record AttendanceProperties(
        @NotBlank String institutionName,
        @NotEmpty List<@NotBlank String> allowedEmailDomains,
        @Valid @NotNull Qr qr,
        List<String> instructorEmails,
        @Valid @NotNull Session session) {

    public AttendanceProperties {
        // Si falta la lista se deja en null para que @NotEmpty dé un mensaje claro al arrancar.
        if (allowedEmailDomains != null) {
            allowedEmailDomains = allowedEmailDomains.stream()
                    .map(domain -> domain == null ? "" : domain.strip().toLowerCase(Locale.ROOT))
                    .toList();
        }
        instructorEmails = normalizeOptional(instructorEmails);
    }

    // Lista opcional: si falta o viene vacía desde una variable de entorno, queda vacía (sin blancos).
    private static List<String> normalizeOptional(List<String> values) {
        if (values == null) {
            return List.of();
        }
        return values.stream()
                .filter(value -> value != null && !value.isBlank())
                .map(value -> value.strip().toLowerCase(Locale.ROOT))
                .toList();
    }

    /**
     * @param windowSeconds     cada cuántos segundos cambia el QR
     * @param toleranceWindows  ventanas anteriores aceptadas (latencia al escanear)
     * @param loginGraceSeconds plazo para iniciar sesión tras escanear sin sesión: el token se valida
     *                          contra el instante del escaneo, no contra el del regreso del login
     */
    public record Qr(@Positive int windowSeconds, @PositiveOrZero int toleranceWindows,
            @Positive int loginGraceSeconds) {
    }

    /**
     * @param maxDurationMinutes una sesión de asistencia se considera cerrada pasado este tiempo desde
     *                           que se abrió, aunque el instructor olvide cerrarla
     */
    public record Session(@Positive int maxDurationMinutes) {

        public Duration maxDuration() {
            return Duration.ofMinutes(maxDurationMinutes);
        }
    }
}
