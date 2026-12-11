package com.edificios.api.dto;

import java.time.LocalDateTime;

public record RegistroLogResponse(
        Long id,
        String modulo,
        String accion,
        Long entidadId,
        String referencia,
        String detalle,
        String nivel,
        LocalDateTime fechaHora
) {
}
