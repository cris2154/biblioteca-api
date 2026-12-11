package com.edificios.api.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record EdificioRequest(
        @NotBlank(message = "La dirección del edificio es obligatoria")
        @Size(min = 4, max = 180, message = "La dirección debe tener entre 4 y 180 caracteres")
        String direccion,

        @NotBlank(message = "El teléfono es obligatorio")
        @Pattern(
                regexp = "^[0-9+()\\s-]{6,25}$",
                message = "El teléfono debe tener entre 6 y 25 caracteres válidos"
        )
        String telefono,

        @NotBlank(message = "El nombre del encargado es obligatorio")
        @Size(min = 2, max = 120, message = "El encargado debe tener entre 2 y 120 caracteres")
        String encargado,

        @NotNull(message = "La cantidad de departamentos es obligatoria")
        @Min(value = 1, message = "Debe tener al menos 1 departamento")
        @Max(value = 500, message = "La capacidad máxima es 500 departamentos")
        Integer cantidadDepartamentos
) {
}
