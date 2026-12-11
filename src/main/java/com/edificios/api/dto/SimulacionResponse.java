package com.edificios.api.dto;

public record SimulacionResponse(
        int edificiosCreados,
        int departamentosCreados,
        String edificioDireccion,
        String mensaje
) {
}
