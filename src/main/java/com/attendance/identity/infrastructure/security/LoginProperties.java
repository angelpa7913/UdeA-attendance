package com.attendance.identity.infrastructure.security;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties(prefix = "attendance.login")
public record LoginProperties(@DefaultValue("true") boolean requireVerifiedEmail) {
}
