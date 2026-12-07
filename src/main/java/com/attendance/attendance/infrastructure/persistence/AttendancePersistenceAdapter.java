package com.attendance.attendance.infrastructure.persistence;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

import com.attendance.attendance.application.port.out.AttendanceRepository;
import com.attendance.attendance.domain.AttendanceRecord;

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
