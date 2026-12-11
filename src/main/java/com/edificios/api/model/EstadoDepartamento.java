package com.edificios.api.model;

public enum EstadoDepartamento {
    DISPONIBLE("Disponible"),
    ALQUILADO("Alquilado"),
    RESERVADO("Reservado"),
    MANTENIMIENTO("En mantenimiento");

    private final String etiqueta;

    EstadoDepartamento(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
