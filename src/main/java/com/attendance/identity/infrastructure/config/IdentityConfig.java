package com.attendance.identity.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.attendance.identity.domain.InstructorAllowlist;

@Configuration(proxyBeanMethods = false)
public class IdentityConfig {

    @Bean
    InstructorAllowlist instructorAllowlist(InstructorProperties properties) {
        return new InstructorAllowlist(properties.instructorEmails());
    }
}
