package com.edificios.api.dto;

import com.edificios.api.model.EstadoDepartamento;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record DepartamentoResponse(
        Long idDepartamento,
        Integer cantidadHabitaciones,
        Integer cantidadBanos,
        BigDecimal precioAlquiler,
        EstadoDepartamento estado,
        String estadoEtiqueta,
        Long idEdificio,
        String edificioDireccion,
        String edificioTelefono,
        String edificioEncargado,
        String descripcion,
        boolean tieneFoto,
        String fotoVersion,
        boolean tieneDocumento,
        String documentoNombre,
        String documentoTipo,
        Long documentoTamano,
        LocalDateTime creadoEn,
        LocalDateTime actualizadoEn
) {
}
