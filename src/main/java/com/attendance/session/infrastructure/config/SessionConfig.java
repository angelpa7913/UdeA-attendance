package com.attendance.session.infrastructure.config;

import java.time.Duration;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.attendance.session.domain.QrPolicy;
import com.attendance.session.domain.SessionPolicy;

/**
 * <h2>Propósito</h2>
 * Convierte la configuración del módulo {@code session} en los valores de dominio que reciben sus servicios.
 *
 * <h2>Responsabilidad SOLID</h2>
 * D: {@code application} depende de {@code SessionPolicy} y {@code QrPolicy}, no de clases de Spring.
 */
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
