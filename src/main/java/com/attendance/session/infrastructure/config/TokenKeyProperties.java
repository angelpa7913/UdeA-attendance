package com.attendance.session.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@ConfigurationProperties(prefix = "attendance.session")
@Validated
public record TokenKeyProperties(@NotBlank @Size(min = 32) String tokenKey) {
}
