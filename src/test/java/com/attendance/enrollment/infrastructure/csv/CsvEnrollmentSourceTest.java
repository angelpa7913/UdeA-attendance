package com.attendance.enrollment.infrastructure.csv;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.groups.Tuple.tuple;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.attendance.enrollment.application.port.out.EnrollmentRow;

/**
 * <h2>Propósito</h2>
 * Escenarios de {@code CsvEnrollmentSource}: comillas, separador, BOM y estructura inválida.
 */
class CsvEnrollmentSourceTest {

    private static final String HEADER = "email,full_name,course_code,course_group,course_name,external_id\n";

    private final CsvEnrollmentSource source = new CsvEnrollmentSource();

    @Test
    void readsQuotedFieldWithCommaWithoutShiftingColumns() {
        final List<EnrollmentRow> rows = read(HEADER + "ana@x.com,\"Pérez, Ana\",MAT-101,01,Cálculo,A-1\n");
        assertThat(rows).containsExactly(new EnrollmentRow("ana@x.com", "Pérez, Ana", "A-1", "MAT-101", "01", "Cálculo"));
    }

    @Test
    void readsEscapedQuotes() {
        final List<EnrollmentRow> rows = read(HEADER + "ana@x.com,\"Ana \"\"la Profe\"\"\",MAT-101,01,Cálculo,\n");
        assertThat(rows).extracting(EnrollmentRow::participantName).containsExactly("Ana \"la Profe\"");
    }

    @Test
    void acceptsSemicolonSeparatorUsedBySpanishExcel() {
        final List<EnrollmentRow> rows = read("email;full_name;course_code;course_group;course_name\n"
                + "ana@x.com;Ana, Pérez;MAT-101;01;Cálculo\n");
        assertThat(rows).extracting(EnrollmentRow::participantName, EnrollmentRow::courseCode)
                .containsExactly(tuple("Ana, Pérez", "MAT-101"));
    }

    @Test
    void ignoresByteOrderMarkHeaderCaseAndBlankLines() {
        final List<EnrollmentRow> rows = read("\uFEFFEMAIL,Full_Name,course_code,course_group,course_name\n\n"
                + " ana@x.com , Ana ,MAT-101,01,Cálculo\n\n");
        assertThat(rows).containsExactly(new EnrollmentRow("ana@x.com", "Ana", "", "MAT-101", "01", "Cálculo"));
    }

    @Test
    void removesByteOrderMarkOnlyAtTheStart() {
        final List<EnrollmentRow> rows = read("\uFEFF" + HEADER + "ana@x.com,An\uFEFFa,MAT-101,01,Cálculo,\n");
        assertThat(rows).extracting(EnrollmentRow::participantName).containsExactly("An\uFEFFa");
    }

    @Test
    void returnsIncompleteRowWithBlankFieldsSoTheServiceReportsIt() {
        assertThat(read(HEADER + "ana@x.com,Ana\n"))
                .containsExactly(new EnrollmentRow("ana@x.com", "Ana", "", "", "", ""));
    }

    @Test
    void acceptsTrailingEmptyColumns() {
        assertThat(read(HEADER + "ana@x.com,Ana,MAT-101,01,Cálculo,A-1,,\n")).hasSize(1);
    }

    @Test
    void rejectsRowWithMoreValuesThanHeaders() {
        assertThatThrownBy(() -> read(HEADER + "ana@x.com,Ana,MAT-101,01,Cálculo,A-1,sobra\n"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("fila 1");
    }

    @Test
    void rejectsUnclosedQuote() {
        assertThatThrownBy(() -> read(HEADER + "ana@x.com,\"Ana,MAT-101,01,Cálculo,A-1\n"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("comillas");
    }

    @Test
    void rejectsMissingRequiredColumns() {
        assertThatThrownBy(() -> read("email,full_name\nana@x.com,Ana\n"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("course_code");
    }

    @Test
    void rejectsEmptyFile() {
        assertThatThrownBy(() -> read("\n  \n")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void reportsReadFailureAsUncheckedIoException() {
        final InputStream broken = new InputStream() {
            @Override
            public int read() throws IOException {
                throw new IOException("Stream closed");
            }
        };
        assertThatThrownBy(() -> source.read(broken)).isInstanceOf(UncheckedIOException.class);
    }

    @Test
    void supportsOnlyCsv() {
        assertThat(source.supports("CSV")).isTrue();
        assertThat(source.supports("xlsx")).isFalse();
    }

    private List<EnrollmentRow> read(String content) {
        return source.read(new ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8)));
    }
}
