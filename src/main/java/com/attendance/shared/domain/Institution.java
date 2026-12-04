package com.attendance.shared.domain;

import java.time.ZoneId;

/**
 * <h2>Propósito</h2>
 * Datos transversales de la institución que usan varios módulos: nombre y zona horaria.
 *
 * <h2>Responsabilidad SOLID</h2>
 * D: los servicios de {@code application} reciben este valor y no la clase de configuración de Spring.
 *
 * <h2>Entradas / salidas</h2>
 * <ul>
 *   <li>{@code String name} (no vacío) y {@code ZoneId timeZone} (en la que se muestran las horas).</li>
 * </ul>
 */
public record Institution(String name, ZoneId timeZone) {

    public Institution {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("El nombre de la institución no puede estar en blanco");
        }
        if (timeZone == null) {
            throw new IllegalArgumentException("La zona horaria es obligatoria");
        }
    }
}
