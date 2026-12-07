package com.attendance.identity.api;

public record CurrentUser(String id, String email, String displayName, Role role) {

    public CurrentUser {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("El id del usuario no puede estar en blanco");
        }
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("El correo del usuario no puede estar en blanco");
        }
    }

    public boolean isInstructor() {
        return role == Role.INSTRUCTOR;
    }
}
