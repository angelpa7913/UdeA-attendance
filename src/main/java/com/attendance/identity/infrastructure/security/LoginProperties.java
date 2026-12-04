package com.attendance.identity.infrastructure.security;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * <h2>Propósito</h2>
 * Configuración del login, propia del módulo {@code identity} ({@code attendance.login.*}).
 *
 * <h2>Entradas / salidas</h2>
 * <ul>
 *   <li>{@code boolean requireVerifiedEmail()}: si es {@code true} (por defecto), solo entran correos
 *       que el proveedor marca expresamente como verificados ({@code email_verified=true}). Google
 *       siempre envía el claim; otros proveedores (algunas configuraciones de Keycloak o Entra ID) no,
 *       y sin el claim nada prueba que el correo pertenezca a quien inicia sesión. Ponerlo en
 *       {@code false} solo si el proveedor no envía el claim y no deja a los usuarios editar su correo.</li>
 * </ul>
 */
@ConfigurationProperties(prefix = "attendance.login")
public record LoginProperties(@DefaultValue("true") boolean requireVerifiedEmail) {
}
