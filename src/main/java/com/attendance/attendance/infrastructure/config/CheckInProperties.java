package com.attendance.attendance.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.Positive;

@ConfigurationProperties(prefix = "attendance.qr")
@Validated
public record CheckInProperties(@Positive int loginGraceSeconds) {
}
