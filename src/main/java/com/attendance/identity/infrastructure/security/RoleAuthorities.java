package com.attendance.identity.infrastructure.security;

import java.util.Collection;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import com.attendance.identity.api.Role;

/**
 * <h2>Propósito</h2>
 * Traduce entre {@code Role} y las authorities de Spring Security ({@code ROLE_INSTRUCTOR}).
 *
 * <h2>Responsabilidad SOLID</h2>
 * S: un único lugar conoce el prefijo {@code ROLE_}; el resto del sistema solo ve {@code Role}.
 */
final class RoleAuthorities {

    private static final String PREFIX = "ROLE_";
    private static final GrantedAuthority INSTRUCTOR = new SimpleGrantedAuthority(PREFIX + Role.INSTRUCTOR.name());

    private RoleAuthorities() {
    }

    static GrantedAuthority instructor() {
        return INSTRUCTOR;
    }

    static Role roleOf(Collection<? extends GrantedAuthority> authorities) {
        return authorities.stream().anyMatch(INSTRUCTOR::equals) ? Role.INSTRUCTOR : Role.PARTICIPANT;
    }
}
