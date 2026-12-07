package com.attendance.attendance.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

public interface AttendanceRecordSpringDataRepository
        extends JpaRepository<AttendanceRecordJpaEntity, AttendanceRecordId> {

    long countBySessionId(long sessionId);

    boolean existsBySessionIdAndParticipantId(long sessionId, long participantId);
}
