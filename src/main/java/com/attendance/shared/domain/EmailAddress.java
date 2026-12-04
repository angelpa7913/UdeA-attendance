package com.attendance.shared.domain;

import java.util.Locale;
import java.util.Optional;

/**
 * <h2>Propósito</h2>
 * Objeto de valor: un correo con formato válido, normalizado en minúsculas, del que se extrae el dominio.
 * Está en el kernel compartido para que el login (identity) y la importación (enrollment) apliquen
 * exactamente la misma regla.
 *
 * <h2>Responsabilidad SOLID</h2>
 * S: solo valida y representa un correo.<br>
 * Sin Spring ni JPA (regla pura).<br>
 *
 * <h2>Entradas / salidas</h2>
 * <ul>
 *   <li>Entrada: {@code String raw}.</li>
 *   <li>Salida: {@code String value()}, {@code String domain()}; {@code normalize(String)} para quien
 *       solo necesita comparar correos sin validarlos.</li>
 * </ul>
 *
 * <h2>Depende de</h2>
 * <ul>
 *   <li>Nada.</li>
 * </ul>
 */
public record EmailAddress(String value) {

    private static final char AT = '@';

    public EmailAddress {
        value = normalize(value);
        if (!isWellFormed(value)) {
            throw new IllegalArgumentException("El correo no tiene un formato válido");
        }
    }

    public static Optional<EmailAddress> parse(String raw) {
        return isWellFormed(normalize(raw)) ? Optional.of(new EmailAddress(raw)) : Optional.empty();
    }

    public String domain() {
        return value.substring(value.indexOf(AT) + 1);
    }

    /** Sin espacios a los lados y en minúsculas; {@code null} se vuelve cadena vacía. No valida el formato. */
    public static String normalize(String raw) {
        return raw == null ? "" : raw.strip().toLowerCase(Locale.ROOT);
    }

    private static boolean isWellFormed(String normalized) {
        final int at = normalized.indexOf(AT);
        return at > 0 && at == normalized.lastIndexOf(AT) && at < normalized.length() - 1;
    }
}
