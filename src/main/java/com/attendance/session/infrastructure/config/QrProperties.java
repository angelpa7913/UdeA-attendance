package com.attendance.session.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

@ConfigurationProperties(prefix = "attendance.qr")
@Validated
public record QrProperties(@Positive int windowSeconds, @PositiveOrZero int toleranceWindows,
        @Positive int imageSize) {
}
