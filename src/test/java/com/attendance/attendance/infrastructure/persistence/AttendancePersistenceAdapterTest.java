package com.attendance.attendance.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.attendance.attendance.domain.AttendanceRecord;

/**
 * <h2>Propósito</h2>
 * {@code AttendancePersistenceAdapter} contra una base real: solo la PK duplicada significa
 * "ya registrado"; cualquier otra violación de integridad se propaga.
 *
 * <h2>Por qué sin transacción</h2>
 * En la app {@code RegisterAttendanceService} no abre transacción: cada operación del repositorio es la
 * suya. La prueba hace lo mismo para que el choque con la PK no deje inutilizada una transacción común.
 */
@DataJpaTest
@Import(AttendancePersistenceAdapter.class)
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class AttendancePersistenceAdapterTest {

    private static final Instant NOW = Instant.parse("2026-03-03T15:00:00Z");
    private static final AtomicInteger SEQUENCE = new AtomicInteger();

    @Autowired
    private AttendancePersistenceAdapter adapter;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void duplicateRegistrationIsReportedAsAlreadyRegistered() {
        final long[] ids = sessionAndParticipant();
        final AttendanceRecord record = new AttendanceRecord(ids[0], ids[1], NOW);

        assertThat(adapter.save(record)).isTrue();
        assertThat(adapter.save(record)).isFalse();
        assertThat(adapter.countBySession(ids[0])).isEqualTo(1);
    }

    @Test
    void otherIntegrityViolationsArePropagated() {
        // La sesión no existe: viola la FK, no la PK. No debe mostrarse como "ya registrado".
        final long participantId = sessionAndParticipant()[1];

        assertThatThrownBy(() -> adapter.save(new AttendanceRecord(999_999L, participantId, NOW)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    // Inserta un curso, una sesión abierta y un participante; devuelve {sessionId, participantId}.
    private long[] sessionAndParticipant() {
        final int n = SEQUENCE.incrementAndGet();
        final long courseId = insert("INSERT INTO courses (code, group_code, name, instructor_email) "
                + "VALUES ('C" + n + "', '01', 'Curso', 'profe@example.com')");
        final long sessionId = insert("INSERT INTO sessions (course_id, instructor_email, secret, opened_at, "
                + "open_course_id) VALUES (" + courseId + ", 'profe@example.com', 'secreto', '"
                + Timestamp.from(NOW) + "', " + courseId + ")");
        final long participantId = insert("INSERT INTO participants (email, full_name) VALUES ('p" + n
                + "@example.com', 'Participante')");
        return new long[] {sessionId, participantId};
    }

    private long insert(String sql) {
        final GeneratedKeyHolder keys = new GeneratedKeyHolder();
        jdbc.update(connection -> connection.prepareStatement(sql, new String[] {"id"}), keys);
        return Objects.requireNonNull(keys.getKey(), "la base no devolvió el id").longValue();
    }
}
