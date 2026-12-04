package com.attendance.identity.infrastructure.config;

import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * <h2>Propósito</h2>
 * Instructores iniciales ({@code attendance.instructor-emails}, variable {@code INSTRUCTOR_EMAILS}),
 * propios del módulo {@code identity}.
 *
 * @param instructorEmails correos con rol de instructor aunque aún no tengan cursos. Nunca es {@code null};
 *                         los blancos (así llega una variable de entorno vacía) se descartan.
 */
@ConfigurationProperties(prefix = "attendance")
public record InstructorProperties(List<String> instructorEmails) {

    public InstructorProperties {
        instructorEmails = instructorEmails == null ? List.of()
                : instructorEmails.stream().filter(email -> email != null && !email.isBlank()).toList();
    }
}
