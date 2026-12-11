package com.biblioteca.api.model;

public enum GeneroLibro {
    NOVELA("Novela"),
    CIENCIA_FICCION("Ciencia Ficción"),
    HISTORIA("Historia"),
    TECNOLOGIA("Tecnología"),
    POESIA("Poesía"),
    ENSAYO("Ensayo"),
    FANTASIA("Fantasía");

    private final String etiqueta;

    GeneroLibro(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
