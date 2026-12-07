package com.attendance.identity.infrastructure.security;

import java.util.Collection;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import com.attendance.identity.api.Role;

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
