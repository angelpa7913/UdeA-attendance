package com.attendance.identity.infrastructure.config;

import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "attendance")
public record InstructorProperties(List<String> instructorEmails) {

    public InstructorProperties {
        instructorEmails = instructorEmails == null ? List.of()
                : instructorEmails.stream().filter(email -> email != null && !email.isBlank()).toList();
    }
}
