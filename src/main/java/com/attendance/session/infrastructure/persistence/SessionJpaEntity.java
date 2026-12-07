package com.attendance.session.infrastructure.persistence;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "sessions")
public class SessionJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "course_id", nullable = false)
    private long courseId;

    @Column(name = "instructor_email", nullable = false, length = 320)
    private String instructorEmail;

    @Column(name = "secret", nullable = false, length = 100)
    private String secret;

    @Column(name = "opened_at", nullable = false)
    private Instant openedAt;

    @Column(name = "closed_at")
    private Instant closedAt;

    @Column(name = "open_course_id")
    private Long openCourseId;

    protected SessionJpaEntity() {
    }

    public SessionJpaEntity(Long id, long courseId, String instructorEmail, String secret, Instant openedAt,
            Instant closedAt) {
        this.id = id;
        this.courseId = courseId;
        this.instructorEmail = instructorEmail;
        this.secret = secret;
        this.openedAt = openedAt;
        this.closedAt = closedAt;
        this.openCourseId = closedAt == null ? courseId : null;
    }

    public Long getId() {
        return id;
    }

    public long getCourseId() {
        return courseId;
    }

    public String getInstructorEmail() {
        return instructorEmail;
    }

    public String getSecret() {
        return secret;
    }

    public Instant getOpenedAt() {
        return openedAt;
    }

    public Instant getClosedAt() {
        return closedAt;
    }
}
