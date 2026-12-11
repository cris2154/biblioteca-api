package com.biblioteca.api.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AutorRequest(
        @NotBlank(message = "El nombre del autor es obligatorio")
        @Size(min = 2, max = 120, message = "El nombre debe tener entre 2 y 120 caracteres")
        String nombre,

        @NotBlank(message = "La nacionalidad es obligatoria")
        @Size(min = 2, max = 80, message = "La nacionalidad debe tener entre 2 y 80 caracteres")
        String nacionalidad,

        @Min(value = 1400, message = "El año de nacimiento debe ser mayor o igual a 1400")
        @Max(value = 2026, message = "El año de nacimiento no puede ser futuro")
        Integer anioNacimiento,

        @Size(max = 500, message = "La biografía no debe superar los 500 caracteres")
        String biografia
) {
}
