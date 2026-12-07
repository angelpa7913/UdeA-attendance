package com.attendance.session.api;

public interface CheckSessionOwnershipUseCase {

    boolean isOwner(long sessionId, String instructorEmail);
}
