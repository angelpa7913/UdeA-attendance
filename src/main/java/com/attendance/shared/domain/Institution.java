package com.attendance.shared.domain;

import java.time.ZoneId;

public record Institution(String name, ZoneId timeZone) {

    public Institution {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("El nombre de la institución no puede estar en blanco");
        }
        if (timeZone == null) {
            throw new IllegalArgumentException("La zona horaria es obligatoria");
        }
    }
}
