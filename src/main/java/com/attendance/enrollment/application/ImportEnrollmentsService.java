package com.attendance.enrollment.application;

import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.attendance.enrollment.api.ImportEnrollmentsUseCase;
import com.attendance.enrollment.api.ImportSummary;
import com.attendance.enrollment.application.port.out.EnrollmentRepository;
import com.attendance.enrollment.application.port.out.EnrollmentRow;
import com.attendance.enrollment.application.port.out.EnrollmentSource;
import com.attendance.enrollment.domain.Enrollment;
import com.attendance.shared.config.AttendanceProperties;
import com.attendance.shared.domain.EmailDomainPolicy;

/**
 * <h2>Propósito</h2>
 * Implementa {@code ImportEnrollmentsUseCase}: elige la fuente, valida filas y guarda.
 *
 * <h2>Responsabilidad SOLID</h2>
 * S: orquesta la importación; la validación de cada fila está en {@code EnrollmentRowValidator} y la
 * resolución de cursos y participantes en {@code ImportBatch}.<br>
 * O: recibe {@code List<EnrollmentSource>} y elige con {@code supports} (sin if por formato).<br>
 *
 * <h2>Entradas / salidas</h2>
 * <ul>
 *   <li>Entrada: sourceType, datos, correo del instructor.</li>
 *   <li>Salida: {@code ImportSummary}. Si otra importación simultánea choca con esta, se propaga
 *       {@code DataIntegrityViolationException} y la transacción completa se revierte.</li>
 * </ul>
 *
 * <h2>Depende de</h2>
 * <ul>
 *   <li>{@code EnrollmentSource}, {@code EnrollmentRepository} (port.out)</li>
 *   <li>{@code AttendanceProperties}, {@code EmailDomainPolicy} (shared)</li>
 * </ul>
 */
@Service
public class ImportEnrollmentsService implements ImportEnrollmentsUseCase {

    private static final Logger LOG = LoggerFactory.getLogger(ImportEnrollmentsService.class);

    private final List<EnrollmentSource> sources;
    private final EnrollmentRepository enrollmentRepository;
    private final EnrollmentRowValidator validator;

    public ImportEnrollmentsService(List<EnrollmentSource> sources, EnrollmentRepository enrollmentRepository,
            AttendanceProperties properties) {
        this.sources = List.copyOf(sources);
        this.enrollmentRepository = enrollmentRepository;
        this.validator = new EnrollmentRowValidator(new EmailDomainPolicy(properties.allowedEmailDomains()));
    }

    @Override
    @Transactional
    public ImportSummary importEnrollments(String sourceType, InputStream data, String instructorEmail) {
        return sources.stream()
                .filter(source -> source.supports(sourceType))
                .findFirst()
                .map(source -> importFrom(source, data, instructorEmail))
                .orElseGet(() -> failure("Tipo de fuente no soportado"));
    }

    private ImportSummary importFrom(EnrollmentSource source, InputStream data, String instructorEmail) {
        final List<EnrollmentRow> rows;
        try {
            rows = source.read(data);
        } catch (IllegalArgumentException e) {
            // Mensaje propio de la fuente ("faltan las columnas ..."): sirve para el usuario.
            LOG.info("Importación rechazada: {}", e.getMessage());
            return failure("No se pudo leer el archivo: " + e.getMessage());
        } catch (UncheckedIOException e) {
            // SECURITY: el detalle técnico va al log, nunca a la pantalla.
            LOG.warn("Error de E/S leyendo el archivo de inscritos", e);
            return failure("No se pudo leer el archivo. Inténtalo de nuevo.");
        }
        return importRows(rows, instructorEmail);
    }

    private ImportSummary importRows(List<EnrollmentRow> rows, String instructorEmail) {
        final ImportBatch batch = ImportBatch.load(enrollmentRepository,
                rows.stream().filter(validator::isValid).toList(), instructorEmail);
        final Set<Enrollment> enrollments = new LinkedHashSet<>();
        final List<String> errors = new ArrayList<>();
        for (int index = 0; index < rows.size(); index++) {
            final int rowNumber = index + 1;
            importRow(rows.get(index), batch, enrollments)
                    .ifPresent(error -> errors.add("Fila " + rowNumber + ": " + error));
        }
        final int imported = enrollmentRepository.enrollAll(enrollments);
        LOG.info("Importación de inscritos: {} filas, {} inscripciones nuevas, {} con error",
                rows.size(), imported, errors.size());
        return new ImportSummary(imported, rows.size() - imported, errors);
    }

    // Devuelve el error de la fila; si es válida, agrega su inscripción al lote.
    private Optional<String> importRow(EnrollmentRow row, ImportBatch batch, Set<Enrollment> enrollments) {
        final Optional<String> invalid = validator.validate(row);
        if (invalid.isPresent()) {
            return invalid;
        }
        final Optional<Enrollment> enrollment = batch.enrollmentFor(row);
        enrollment.ifPresent(enrollments::add);
        return enrollment.isPresent() ? Optional.empty() : Optional.of("el curso pertenece a otro instructor");
    }

    private static ImportSummary failure(String error) {
        return new ImportSummary(0, 0, List.of(error));
    }
}
