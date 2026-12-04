package com.attendance;

import static org.assertj.core.api.Assertions.assertThatCode;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;
import org.springframework.modulith.docs.Documenter;

/**
 * <h2>Propósito</h2>
 * Verifica con Spring Modulith que ningún módulo use partes internas de otro
 * (solo su paquete {@code api}) y que no haya ciclos entre módulos.
 *
 * <h2>Responsabilidad SOLID</h2>
 * Protege la D y la S a nivel de módulos: el diseño se valida en cada build, no solo en revisiones.
 *
 * <h2>Entradas / salidas</h2>
 * Entrada: las clases bajo {@code com.attendance}. Salida: la prueba pasa o lista las violaciones.
 *
 * <h2>Depende de</h2>
 * {@code spring-modulith-starter-test}. No levanta el contexto de Spring.
 */
class ModularityTest {

    private static final ApplicationModules MODULES = ApplicationModules.of(AttendanceApplication.class);

    @Test
    void verifiesModularStructure() {
        MODULES.verify();
    }

    @Test
    void writesDocumentation() {
        assertThatCode(() -> new Documenter(MODULES).writeDocumentation()).doesNotThrowAnyException();
    }
}
