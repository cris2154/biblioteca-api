package com.edificios.api.dto;

import java.time.LocalDateTime;

public record EdificioResponse(
        Long idEdificio,
        String distrito,
        String direccion,
        String telefono,
        String encargado,
        Integer cantidadDepartamentos,
        long departamentosRegistrados,
        long departamentosDisponibles,
        boolean tieneFoto,
        String fotoVersion,
        LocalDateTime creadoEn
) {
}
