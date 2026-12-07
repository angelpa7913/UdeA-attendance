package com.attendance.enrollment.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.util.unit.DataSize;

@ConfigurationProperties(prefix = "attendance.import")
public record ImportProperties(@DefaultValue("1MB") DataSize maxFileSize) {
}
