package com.attendance.attendance.infrastructure.config;

import java.time.Duration;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.attendance.attendance.domain.CheckInPolicy;

@Configuration(proxyBeanMethods = false)
public class AttendanceModuleConfig {

    @Bean
    CheckInPolicy checkInPolicy(CheckInProperties properties) {
        return new CheckInPolicy(Duration.ofSeconds(properties.loginGraceSeconds()));
    }
}
