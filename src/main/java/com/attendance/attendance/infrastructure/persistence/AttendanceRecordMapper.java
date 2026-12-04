package com.attendance.attendance.infrastructure.persistence;

import com.attendance.attendance.domain.AttendanceRecord;

/**
 * <h2>Propósito</h2>
 * Convierte {@code AttendanceRecord} ↔ {@code AttendanceRecordJpaEntity}.
 *
 * <h2>Responsabilidad SOLID</h2>
 * S: solo conversión.<br>
 *
 * <h2>Entradas / salidas</h2>
 * <ul>
 *   <li>{@code toJpa}: el módulo solo escribe registros; los lee el reporte desde la vista.</li>
 * </ul>
 *
 * <h2>Depende de</h2>
 * <ul>
 *   <li>{@code AttendanceRecord}, {@code AttendanceRecordJpaEntity}</li>
 * </ul>
 */
public final class AttendanceRecordMapper {

    private AttendanceRecordMapper() {
    }

    static AttendanceRecordJpaEntity toJpa(AttendanceRecord attendanceRecord) {
        return new AttendanceRecordJpaEntity(attendanceRecord.sessionId(), attendanceRecord.participantId(),
                attendanceRecord.registeredAt());
    }
}
