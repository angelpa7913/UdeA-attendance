package com.attendance.identity.infrastructure.web;

import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import com.attendance.identity.infrastructure.security.SecurityConfig;

@ControllerAdvice
public class LoginLinkAdvice {

    @ModelAttribute("loginPath")
    public String loginPath() {
        return SecurityConfig.LOGIN_PATH;
    }
}
