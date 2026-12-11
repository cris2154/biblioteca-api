package com.biblioteca.api.dto;

import com.biblioteca.api.model.GeneroLibro;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record LibroRequest(
        @NotBlank(message = "El título del libro es obligatorio")
        @Size(min = 2, max = 180, message = "El título debe tener entre 2 y 180 caracteres")
        String titulo,

        @NotBlank(message = "El ISBN es obligatorio")
        @Pattern(
                regexp = "^[0-9Xx-]{10,20}$",
                message = "El ISBN debe tener entre 10 y 20 caracteres válidos (dígitos, guiones o X)"
        )
        String isbn,

        @NotNull(message = "El año de publicación es obligatorio")
        @Min(value = 1450, message = "El año de publicación debe ser mayor o igual a 1450")
        @Max(value = 2026, message = "El año de publicación no puede ser futuro")
        Integer anioPublicacion,

        @NotNull(message = "El género literario es obligatorio")
        GeneroLibro genero,

        @NotNull(message = "El stock es obligatorio")
        @Min(value = 0, message = "El stock no puede ser negativo")
        @Max(value = 9999, message = "El stock máximo permitido es 9999")
        Integer stock,

        @NotNull(message = "Debe seleccionar un autor")
        Long autorId,

        @Size(max = 1500, message = "La sinopsis no debe superar los 1500 caracteres")
        String sinopsis
) {
}
