package com.biblioteca.api.dto;

import com.biblioteca.api.model.GeneroLibro;

import java.time.LocalDateTime;

public record LibroResponse(
        Long id,
        String titulo,
        String isbn,
        Integer anioPublicacion,
        GeneroLibro genero,
        String generoEtiqueta,
        Integer stock,
        Boolean disponible,
        Long autorId,
        String autorNombre,
        LocalDateTime creadoEn,
        LocalDateTime actualizadoEn
) {
}
