package com.attendance;

import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * <h2>Propósito</h2>
 * La misma prueba de punta a punta de {@code AttendanceFlowIntegrationTest}, pero sobre PostgreSQL,
 * el motor de producción: migraciones de Flyway, vistas del reporte, restricción única de sesiones
 * abiertas y conversión de {@code Instant} a {@code TIMESTAMP WITH TIME ZONE}.
 *
 * <h2>Cómo se ejecuta</h2>
 * {@code mvn verify -Pit} (necesita Docker). Sin el perfil {@code it} no corre: así {@code mvn verify}
 * no exige Docker. La imagen es la misma de {@code compose.yaml}.
 *
 * <h2>Por qué hereda</h2>
 * {@code @ServiceConnection} reemplaza la conexión H2 de la clase base por la del contenedor; los
 * pasos y las aserciones son exactamente los mismos.
 */
@Testcontainers
class PostgresAttendanceFlowIT extends AttendanceFlowIntegrationTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:17-alpine");
}
