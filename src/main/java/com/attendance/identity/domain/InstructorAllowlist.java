package com.attendance.identity.domain;

import java.util.Collection;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * <h2>Propósito</h2>
 * Regla pura: ¿este correo está autorizado por configuración como instructor?
 *
 * <h2>Por qué existe</h2>
 * El rol de instructor se deduce de tener cursos, pero los cursos solo los puede importar un
 * instructor. Sin esta lista, en una base vacía (producción) nadie podría importar el primer curso.
 *
 * <h2>Responsabilidad SOLID</h2>
 * S: una pregunta. Sin Spring: recibe la lista ya leída de la configuración.<br>
 * O: la lista vive en {@code attendance.instructor-emails}; cambiarla no toca código.
 *
 * <h2>Entradas / salidas</h2>
 * <ul>
 *   <li>Entrada: lista de correos (puede estar vacía).</li>
 *   <li>Salida: {@code boolean contains(String email)}, sin distinguir mayúsculas.</li>
 * </ul>
 */
public final class InstructorAllowlist {

    private final Set<String> emails;

    public InstructorAllowlist(Collection<String> emails) {
        this.emails = emails.stream()
                .map(email -> email.strip().toLowerCase(Locale.ROOT))
                .collect(Collectors.toUnmodifiableSet());
    }

    public boolean contains(String email) {
        return email != null && emails.contains(email.strip().toLowerCase(Locale.ROOT));
    }
}
