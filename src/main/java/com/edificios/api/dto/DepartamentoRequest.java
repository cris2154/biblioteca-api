package com.edificios.api.dto;

import com.edificios.api.model.EstadoDepartamento;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record DepartamentoRequest(
        @NotNull(message = "La cantidad de habitaciones es obligatoria")
        @Min(value = 1, message = "Debe tener al menos 1 habitación")
        @Max(value = 20, message = "Máximo 20 habitaciones permitidas")
        Integer cantidadHabitaciones,

        @NotNull(message = "La cantidad de baños es obligatoria")
        @Min(value = 1, message = "Debe tener al menos 1 baño")
        @Max(value = 15, message = "Máximo 15 baños permitidos")
        Integer cantidadBanos,

        @NotNull(message = "El precio de alquiler es obligatorio")
        @DecimalMin(value = "1.00", message = "El precio mínimo de alquiler es 1.00")
        @DecimalMax(value = "999999.99", message = "El precio supera el límite permitido")
        @Digits(integer = 6, fraction = 2, message = "El precio admite hasta 6 enteros y 2 decimales")
        BigDecimal precioAlquiler,

        @NotNull(message = "El estado es obligatorio")
        EstadoDepartamento estado,

        @NotNull(message = "Debe seleccionar un edificio")
        Long idEdificio,

        @Size(max = 1200, message = "La descripción no debe superar los 1200 caracteres")
        String descripcion
) {
}
