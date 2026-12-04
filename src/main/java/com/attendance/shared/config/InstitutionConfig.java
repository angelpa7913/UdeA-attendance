package com.attendance.shared.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.attendance.shared.domain.EmailDomainPolicy;
import com.attendance.shared.domain.Institution;

/**
 * <h2>Propósito</h2>
 * Publica como valores de dominio la configuración transversal, para que los servicios de
 * {@code application} no dependan de {@code AttendanceProperties} (una clase de Spring).
 */
@Configuration(proxyBeanMethods = false)
public class InstitutionConfig {

    @Bean
    Institution institution(AttendanceProperties properties) {
        return new Institution(properties.institutionName(), properties.timeZone());
    }

    @Bean
    EmailDomainPolicy emailDomainPolicy(AttendanceProperties properties) {
        return new EmailDomainPolicy(properties.allowedEmailDomains());
    }
}
