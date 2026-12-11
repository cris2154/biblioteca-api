package com.edificios.api.dto;

import java.math.BigDecimal;

public record ResumenInmueblesResponse(
        long totalEdificios,
        long totalDepartamentos,
        long departamentosDisponibles,
        long departamentosAlquilados,
        long conDocumentoDigital,
        BigDecimal precioPromedioDisponible
) {
}
