package com.biblioteca.api.dto;

public record ResumenBibliotecaResponse(
        long totalLibros,
        long librosDisponibles,
        long totalEjemplares,
        long totalAutores,
        long librosConLectura
) {
}
