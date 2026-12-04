package com.attendance.enrollment.application;

import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.IntStream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.attendance.enrollment.api.ImportEnrollmentsUseCase;
import com.attendance.enrollment.api.ImportSummary;
import com.attendance.enrollment.application.port.out.EnrollmentImportRepository;
import com.attendance.enrollment.application.port.out.EnrollmentRow;
import com.attendance.enrollment.application.port.out.EnrollmentSource;
import com.attendance.enrollment.domain.Enrollment;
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
 *   <li>{@code EnrollmentSource}, {@code EnrollmentImportRepository} (port.out)</li>
 *   <li>{@code AttendanceProperties}, {@code EmailDomainPolicy} (shared)</li>
 * </ul>
 */
@Service
public class ImportEnrollmentsService implements ImportEnrollmentsUseCase {

    private static final Logger LOG = LoggerFactory.getLogger(ImportEnrollmentsService.class);

    private final List<EnrollmentSource> sources;
    private final EnrollmentImportRepository importRepository;
    private final EnrollmentRowValidator validator;

    public ImportEnrollmentsService(List<EnrollmentSource> sources, EnrollmentImportRepository importRepository,
            EmailDomainPolicy emailDomainPolicy) {
        this.sources = List.copyOf(sources);
        this.importRepository = importRepository;
        this.validator = new EnrollmentRowValidator(emailDomainPolicy);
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
        // Cada fila se valida una sola vez; el lote solo carga lo que necesitan las válidas.
        final List<Optional<String>> validation = rows.stream().map(validator::validate).toList();
        final List<EnrollmentRow> validRows = IntStream.range(0, rows.size())
                .filter(index -> validation.get(index).isEmpty())
                .mapToObj(rows::get)
                .toList();
        final ImportBatch batch = ImportBatch.load(importRepository, validRows, instructorEmail);
        final Set<Enrollment> enrollments = new LinkedHashSet<>();
        final List<String> errors = new ArrayList<>();
        for (int index = 0; index < rows.size(); index++) {
            final int rowNumber = index + 1;
            final EnrollmentRow row = rows.get(index);
            final Optional<String> error = validation.get(index).or(() -> enroll(row, batch, enrollments));
            error.ifPresent(message -> errors.add("Fila " + rowNumber + ": " + message));
        }
        final int imported = importRepository.enrollAll(enrollments);
        LOG.info("Importación de inscritos: {} filas, {} inscripciones nuevas, {} con error",
                rows.size(), imported, errors.size());
        return new ImportSummary(imported, rows.size() - imported, errors);
    }

    // Fila ya validada: agrega su inscripción al lote o devuelve por qué no se pudo.
    private static Optional<String> enroll(EnrollmentRow row, ImportBatch batch, Set<Enrollment> enrollments) {
        final Optional<Enrollment> enrollment = batch.enrollmentFor(row);
        enrollment.ifPresent(enrollments::add);
        return enrollment.isPresent() ? Optional.empty() : Optional.of("el curso pertenece a otro instructor");
    }

    private static ImportSummary failure(String error) {
        return new ImportSummary(0, 0, List.of(error));
    }
}
