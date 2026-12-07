package com.attendance.session.application.port.out;

import java.util.Optional;

import com.attendance.session.domain.ClassSession;

public interface SessionRepository {

    ClassSession save(ClassSession session);

    Optional<ClassSession> findById(long id);

    Optional<ClassSession> findOpenByCourse(long courseId);

    Optional<ClassSession> saveNewOpen(ClassSession session);
}
