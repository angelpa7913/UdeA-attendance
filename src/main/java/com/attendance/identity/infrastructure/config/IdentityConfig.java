package com.attendance.identity.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.attendance.identity.domain.InstructorAllowlist;

/**
 * <h2>Propósito</h2>
 * Convierte la configuración del módulo {@code identity} en el valor de dominio que recibe {@code RoleResolver}.
 */
@Configuration(proxyBeanMethods = false)
public class IdentityConfig {

    @Bean
    InstructorAllowlist instructorAllowlist(InstructorProperties properties) {
        return new InstructorAllowlist(properties.instructorEmails());
    }
}
