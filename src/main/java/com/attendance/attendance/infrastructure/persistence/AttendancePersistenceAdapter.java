package com.attendance.attendance.infrastructure.persistence;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

import com.attendance.attendance.application.port.out.AttendanceRepository;
import com.attendance.attendance.domain.AttendanceRecord;

/**
 * <h2>Propósito</h2>
 * Implementa {@code AttendanceRepository} con Spring Data.
 *
 * <h2>Responsabilidad SOLID</h2>
 * D/L: adaptador intercambiable.<br>
 *
 * <h2>Entradas / salidas</h2>
 * <ul>
 *   <li>Las del puerto.</li>
 * </ul>
 *
 * <h2>Depende de</h2>
 * <ul>
 *   <li>{@code AttendanceRepository} (port.out)</li>
 *   <li>{@code AttendanceRecordSpringDataRepository}, {@code AttendanceRecordMapper}</li>
 * </ul>
 */
@Component
public class AttendancePersistenceAdapter implements AttendanceRepository {

    private static final Logger LOG = LoggerFactory.getLogger(AttendancePersistenceAdapter.class);

    private final AttendanceRecordSpringDataRepository records;

    public AttendancePersistenceAdapter(AttendanceRecordSpringDataRepository records) {
        this.records = records;
    }

    @Override
    public boolean exists(long sessionId, long participantId) {
        return records.existsBySessionIdAndParticipantId(sessionId, participantId);
    }

    @Override
    public boolean save(AttendanceRecord attendanceRecord) {
        try {
            records.saveAndFlush(AttendanceRecordMapper.toJpa(attendanceRecord));
            return true;
        } catch (DataIntegrityViolationException e) {
            // Solo la PK duplicada (otro registro simultáneo del mismo participante) es "ya registrado".
            // Cualquier otra violación (p. ej. una FK) es un error real: se deja en el log y se propaga.
            if (exists(attendanceRecord.sessionId(), attendanceRecord.participantId())) {
                return false;
            }
            LOG.warn("No se pudo guardar la asistencia de la sesión {}: violación de integridad inesperada",
                    attendanceRecord.sessionId(), e);
            throw e;
        }
    }

    @Override
    public long countBySession(long sessionId) {
        return records.countBySessionId(sessionId);
    }
}
