package com.attendance.attendance.infrastructure.persistence;

import java.time.Instant;

import org.springframework.data.domain.Persistable;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

@Entity
@Table(name = "attendance_records")
@IdClass(AttendanceRecordId.class)
public class AttendanceRecordJpaEntity implements Persistable<AttendanceRecordId> {

    @Id
    @Column(name = "session_id")
    private Long sessionId;

    @Id
    @Column(name = "participant_id")
    private Long participantId;

    @Column(name = "registered_at", nullable = false)
    private Instant registeredAt;

    protected AttendanceRecordJpaEntity() {
    }

    public AttendanceRecordJpaEntity(Long sessionId, Long participantId, Instant registeredAt) {
        this.sessionId = sessionId;
        this.participantId = participantId;
        this.registeredAt = registeredAt;
    }

    @Override
    public AttendanceRecordId getId() {
        return new AttendanceRecordId(sessionId, participantId);
    }

    @Override
    public boolean isNew() {
        return true;
    }

    public Long getSessionId() {
        return sessionId;
    }

    public Long getParticipantId() {
        return participantId;
    }

    public Instant getRegisteredAt() {
        return registeredAt;
    }
}
