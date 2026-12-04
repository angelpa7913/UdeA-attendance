/**
 * <h2>Propósito</h2>
 * API pública del módulo {@code attendance}: casos de uso (puertos de entrada) y DTOs.
 *
 * <h2>Responsabilidad SOLID</h2>
 * D: los demás módulos dependen solo de estas interfaces, nunca de la implementación.<br>
 *
 * <h2>Entradas / salidas</h2>
 * <ul>
 *   <li>Expone: interfaces {@code *UseCase} y records DTO.</li>
 * </ul>
 *
 * <h2>Depende de</h2>
 * <ul>
 *   <li>{@code shared}</li>
 * </ul>
 */
@org.springframework.modulith.NamedInterface("api")
package com.attendance.attendance.api;
