package com.attendance.identity.application;

import org.springframework.stereotype.Component;

import com.attendance.identity.api.InstructorDirectory;
import com.attendance.identity.api.Role;
import com.attendance.identity.domain.InstructorAllowlist;
import com.attendance.shared.config.AttendanceProperties;

/**
 * <h2>Propósito</h2>
 * Decide el rol de un correo: instructor si está en la lista de la configuración o si ya tiene cursos.
 *
 * <h2>Por qué existe</h2>
 * El rol se calcula una sola vez, al iniciar sesión, y queda como authority de Spring Security. Así
 * {@code SecurityConfig} puede exigirlo para {@code /instructor/**} sin que cada controlador se acuerde.
 * Consecuencia: si cambia {@code INSTRUCTOR_EMAILS} o el instructor importa su primer curso sin estar en
 * la lista, el nuevo rol aplica desde su siguiente inicio de sesión.
 *
 * <h2>Responsabilidad SOLID</h2>
 * S: solo la regla del rol, en un único lugar.<br>
 * D: el directorio de instructores llega por su interfaz ({@code InstructorDirectory}).
 *
 * <h2>Entradas / salidas</h2>
 * <ul>
 *   <li>Entrada: correo normalizado.</li>
 *   <li>Salida: {@code Role}.</li>
 * </ul>
 */
@Component
public class RoleResolver {

    private final InstructorDirectory instructorDirectory;
    private final InstructorAllowlist instructorAllowlist;

    public RoleResolver(InstructorDirectory instructorDirectory, AttendanceProperties properties) {
        this.instructorDirectory = instructorDirectory;
        this.instructorAllowlist = new InstructorAllowlist(properties.instructorEmails());
    }

    // SECURITY: la lista da permiso para importar cursos (y quedar como su instructor). Se consulta
    // primero porque es gratis; el directorio implica una consulta a la base.
    public Role roleOf(String email) {
        final boolean instructor = instructorAllowlist.contains(email) || instructorDirectory.isInstructor(email);
        return instructor ? Role.INSTRUCTOR : Role.PARTICIPANT;
    }
}
