package com.attendance.identity.infrastructure.web;

import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import com.attendance.identity.api.CurrentUser;
import com.attendance.identity.api.GetCurrentUserUseCase;

@ControllerAdvice
public class CurrentUserModelAdvice {

    private final GetCurrentUserUseCase getCurrentUser;

    public CurrentUserModelAdvice(GetCurrentUserUseCase getCurrentUser) {
        this.getCurrentUser = getCurrentUser;
    }

    @ModelAttribute("currentUser")
    public CurrentUser currentUser() {
        return getCurrentUser.currentUser().orElse(null);
    }
}
