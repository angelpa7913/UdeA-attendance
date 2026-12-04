package com.attendance.enrollment.infrastructure.csv;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.springframework.stereotype.Component;

import com.attendance.enrollment.application.port.out.EnrollmentRow;
import com.attendance.enrollment.application.port.out.EnrollmentSource;

/**
 * <h2>Propósito</h2>
 * Implementa {@code EnrollmentSource} para archivos CSV.
 *
 * <h2>Responsabilidad SOLID</h2>
 * O: un formato = una clase. S: solo parsea CSV.<br>
 *
 * <h2>Entradas / salidas</h2>
 * <ul>
 *   <li>{@code supports("csv")} → true.</li>
 *   <li>{@code read(InputStream)} → {@code List<EnrollmentRow>}. La primera fila son los encabezados
 *       ({@code email, full_name, course_code, course_group, course_name} obligatorios;
 *       {@code external_id} opcional), en cualquier orden y sin distinguir mayúsculas.</li>
 * </ul>
 *
 * <h2>Formato aceptado</h2>
 * <ul>
 *   <li>Campos entre comillas con comas o comillas escapadas ({@code ""}) dentro: {@code "Pérez, Ana"}.</li>
 *   <li>Separador {@code ,} o {@code ;} (el que usa Excel con configuración regional en español): se
 *       deduce de la fila de encabezados.</li>
 *   <li>UTF-8, con o sin BOM. Las filas en blanco se ignoran.</li>
 *   <li>Una fila con más valores que encabezados rechaza el archivo: casi siempre es una comilla mal
 *       cerrada o un separador equivocado, y aceptarla desplazaría las columnas.</li>
 * </ul>
 *
 * <h2>Depende de</h2>
 * <ul>
 *   <li>{@code EnrollmentSource}, {@code EnrollmentRow} (port.out)</li>
 *   <li>Apache Commons CSV</li>
 * </ul>
 */
@Component
public class CsvEnrollmentSource implements EnrollmentSource {

    private static final String SOURCE_TYPE = "csv";
    private static final char COMMA = ',';
    private static final char SEMICOLON = ';';
    // Escrito como escape: el carácter real es invisible y un editor podría borrarlo sin que se note.
    private static final String BYTE_ORDER_MARK = "\uFEFF";
    private static final String EMAIL = "email";
    private static final String FULL_NAME = "full_name";
    private static final String EXTERNAL_ID = "external_id";
    private static final String COURSE_CODE = "course_code";
    private static final String COURSE_GROUP = "course_group";
    private static final String COURSE_NAME = "course_name";
    private static final List<String> REQUIRED_COLUMNS =
            List.of(EMAIL, FULL_NAME, COURSE_CODE, COURSE_GROUP, COURSE_NAME);

    @Override
    public boolean supports(String sourceType) {
        return SOURCE_TYPE.equalsIgnoreCase(sourceType);
    }

    @Override
    public List<EnrollmentRow> read(InputStream data) {
        // Excel antepone el BOM al guardar en UTF-8; solo se quita al inicio, nunca dentro de los datos.
        final String raw = readAll(data);
        final String content = raw.startsWith(BYTE_ORDER_MARK) ? raw.substring(1) : raw;
        final List<CSVRecord> records = parse(content, delimiterOf(content)).stream()
                .filter(record -> !isBlank(record))
                .toList();
        if (records.isEmpty()) {
            throw new IllegalArgumentException("el archivo está vacío");
        }
        final List<String> headers = parseHeaders(records.get(0));
        return records.stream().skip(1).map(record -> toRow(headers, record)).toList();
    }

    // El tamaño ya lo limita spring.servlet.multipart (1 MB), así que se puede leer completo.
    private static String readAll(InputStream data) {
        try (data) {
            return new String(data.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    // Se usa el separador que más aparece en la primera línea (la de encabezados).
    private static char delimiterOf(String content) {
        final String firstLine = content.lines().filter(line -> !line.isBlank()).findFirst().orElse("");
        final long semicolons = firstLine.chars().filter(c -> c == SEMICOLON).count();
        final long commas = firstLine.chars().filter(c -> c == COMMA).count();
        return semicolons > commas ? SEMICOLON : COMMA;
    }

    // El contenido ya está en memoria: un error del parser es de formato (comillas sin cerrar), no de E/S.
    private static List<CSVRecord> parse(String content, char delimiter) {
        final CSVFormat format = CSVFormat.DEFAULT.builder()
                .setDelimiter(delimiter)
                .setIgnoreSurroundingSpaces(true)
                .get();
        try (CSVParser parser = CSVParser.parse(content, format)) {
            return parser.getRecords();
        } catch (IOException | UncheckedIOException e) {
            throw new IllegalArgumentException("el CSV no tiene un formato válido (revisa las comillas)", e);
        }
    }

    private static List<String> parseHeaders(CSVRecord record) {
        final List<String> headers = record.stream()
                .map(header -> header.strip().toLowerCase(Locale.ROOT))
                .toList();
        final List<String> missing = REQUIRED_COLUMNS.stream().filter(column -> !headers.contains(column)).toList();
        if (!missing.isEmpty()) {
            throw new IllegalArgumentException("faltan las columnas " + String.join(", ", missing));
        }
        return headers;
    }

    private static EnrollmentRow toRow(List<String> headers, CSVRecord record) {
        requireNoExtraValues(headers, record);
        final Function<String, String> column = name -> valueAt(record, headers.indexOf(name));
        return new EnrollmentRow(column.apply(EMAIL), column.apply(FULL_NAME), column.apply(EXTERNAL_ID),
                column.apply(COURSE_CODE), column.apply(COURSE_GROUP), column.apply(COURSE_NAME));
    }

    // Columnas vacías de más al final (Excel a veces las agrega) no son un problema; valores de más, sí.
    private static void requireNoExtraValues(List<String> headers, CSVRecord record) {
        final boolean hasExtraValues = record.stream().skip(headers.size()).anyMatch(value -> !value.isBlank());
        if (hasExtraValues) {
            throw new IllegalArgumentException("la fila " + (record.getRecordNumber() - 1)
                    + " tiene más valores que encabezados (revisa las comillas y el separador)");
        }
    }

    private static String valueAt(CSVRecord record, int index) {
        return index >= 0 && index < record.size() ? record.get(index).strip() : "";
    }

    private static boolean isBlank(CSVRecord record) {
        return record.stream().allMatch(String::isBlank);
    }
}
