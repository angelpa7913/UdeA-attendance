package com.attendance.session.infrastructure.config;

import java.time.Duration;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.attendance.session.domain.QrPolicy;
import com.attendance.session.domain.SessionPolicy;

@Configuration(proxyBeanMethods = false)
public class SessionConfig {

    @Bean
    SessionPolicy sessionPolicy(SessionProperties properties) {
        return new SessionPolicy(Duration.ofMinutes(properties.maxDurationMinutes()));
    }

    @Bean
    QrPolicy qrPolicy(QrProperties properties) {
        return new QrPolicy(properties.windowSeconds(), properties.toleranceWindows());
    }
}
