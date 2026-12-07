package com.attendance.session.application;

import org.springframework.stereotype.Service;

import com.attendance.session.api.CheckSessionOwnershipUseCase;
import com.attendance.session.application.port.out.SessionRepository;

@Service
public class CheckSessionOwnershipService implements CheckSessionOwnershipUseCase {

    private final SessionRepository sessionRepository;

    public CheckSessionOwnershipService(SessionRepository sessionRepository) {
        this.sessionRepository = sessionRepository;
    }

    @Override
    public boolean isOwner(long sessionId, String instructorEmail) {
        return sessionRepository.findById(sessionId).filter(session -> session.isOwnedBy(instructorEmail)).isPresent();
    }
}
