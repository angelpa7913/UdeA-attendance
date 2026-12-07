package com.attendance.shared.config;

import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice
public class InstitutionModelAdvice {

    private final AttendanceProperties properties;

    public InstitutionModelAdvice(AttendanceProperties properties) {
        this.properties = properties;
    }

    @ModelAttribute("institutionName")
    public String institutionName() {
        return properties.institutionName();
    }
}
