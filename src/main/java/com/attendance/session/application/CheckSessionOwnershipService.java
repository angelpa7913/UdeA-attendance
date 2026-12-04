package com.attendance.session.application;

import org.springframework.stereotype.Service;

import com.attendance.session.api.CheckSessionOwnershipUseCase;
import com.attendance.session.application.port.out.SessionRepository;

/**
 * <h2>Propósito</h2>
 * Implementa {@code CheckSessionOwnershipUseCase} con la regla del dominio ({@code ClassSession.isOwnedBy}).
 *
 * <h2>Depende de</h2>
 * <ul>
 *   <li>{@code SessionRepository} (port.out)</li>
 * </ul>
 */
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
