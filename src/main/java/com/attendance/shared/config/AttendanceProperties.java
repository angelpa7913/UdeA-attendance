package com.attendance.shared.config;

import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

@ConfigurationProperties(prefix = "attendance")
@Validated
public record AttendanceProperties(
        @NotBlank String institutionName,
        @NotEmpty List<@NotBlank String> allowedEmailDomains,
        ZoneId timeZone) {

    public AttendanceProperties {
        if (allowedEmailDomains != null) {
            allowedEmailDomains = allowedEmailDomains.stream()
                    .map(domain -> domain == null ? "" : domain.strip().toLowerCase(Locale.ROOT))
                    .toList();
        }
        timeZone = timeZone == null ? ZoneOffset.UTC : timeZone;
    }
}
