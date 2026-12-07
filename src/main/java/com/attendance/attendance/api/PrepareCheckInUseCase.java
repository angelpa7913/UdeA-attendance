package com.attendance.attendance.api;

public interface PrepareCheckInUseCase {

    CheckInPreparation prepare(String rawToken);
}
