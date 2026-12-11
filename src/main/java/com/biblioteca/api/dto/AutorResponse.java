package com.biblioteca.api.dto;

import java.time.LocalDateTime;

public record AutorResponse(
        Long id,
        String nombre,
        String nacionalidad,
        Integer anioNacimiento,
        String biografia,
        long totalLibros,
        LocalDateTime creadoEn
) {
}
