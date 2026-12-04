package com.attendance.enrollment.application;

import java.util.Optional;
import java.util.stream.Stream;

import com.attendance.enrollment.application.port.out.EnrollmentRow;
import com.attendance.shared.domain.EmailAddress;
import com.attendance.shared.domain.EmailDomainPolicy;

/**
 * <h2>Propósito</h2>
 * Valida una fila de inscripción antes de guardarla: campos obligatorios, largo máximo (igual al de
 * las columnas de la base) y correo de un dominio permitido.
 *
 * <h2>Responsabilidad SOLID</h2>
 * S: solo valida; {@code ImportEnrollmentsService} orquesta. La regla del correo es la misma del
 * login ({@code EmailAddress} y {@code EmailDomainPolicy}, en shared).
 *
 * <h2>Entradas / salidas</h2>
 * <ul>
 *   <li>Entrada: {@code EnrollmentRow}.</li>
 *   <li>Salida: {@code Optional<String>} con el motivo del rechazo, vacío si la fila es válida.</li>
 * </ul>
 */
final class EnrollmentRowValidator {

    private static final int MAX_EMAIL_LENGTH = 320;
    private static final int MAX_NAME_LENGTH = 200;
    private static final int MAX_EXTERNAL_ID_LENGTH = 100;
    private static final int MAX_CODE_LENGTH = 50;

    private final EmailDomainPolicy emailDomainPolicy;

    EnrollmentRowValidator(EmailDomainPolicy emailDomainPolicy) {
        this.emailDomainPolicy = emailDomainPolicy;
    }

    Optional<String> validate(EnrollmentRow row) {
        if (hasBlankRequiredField(row)) {
            return Optional.of("faltan datos obligatorios");
        }
        if (exceedsColumnLimits(row)) {
            return Optional.of("algún valor es demasiado largo");
        }
        if (EmailAddress.parse(row.participantEmail()).filter(emailDomainPolicy::isAllowed).isEmpty()) {
            return Optional.of("correo inválido o de un dominio no permitido");
        }
        return Optional.empty();
    }

    boolean isValid(EnrollmentRow row) {
        return validate(row).isEmpty();
    }

    private static boolean hasBlankRequiredField(EnrollmentRow row) {
        return Stream.of(row.participantEmail(), row.participantName(), row.courseCode(), row.courseGroup(),
                row.courseName()).anyMatch(value -> value == null || value.isBlank());
    }

    private static boolean exceedsColumnLimits(EnrollmentRow row) {
        return row.participantEmail().strip().length() > MAX_EMAIL_LENGTH
                || row.participantName().strip().length() > MAX_NAME_LENGTH
                || row.courseName().strip().length() > MAX_NAME_LENGTH
                || row.courseCode().strip().length() > MAX_CODE_LENGTH
                || row.courseGroup().strip().length() > MAX_CODE_LENGTH
                || row.externalId() != null && row.externalId().strip().length() > MAX_EXTERNAL_ID_LENGTH;
    }
}
