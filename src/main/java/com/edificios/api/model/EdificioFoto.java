package com.edificios.api.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

@Entity
@Table(name = "edificio_fotos")
public class EdificioFoto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_edificio", nullable = false, unique = true)
    private Edificio edificio;

    @Column(name = "nombre_original", nullable = false, length = 180)
    private String nombreOriginal;

    @Column(name = "content_type", nullable = false, length = 100)
    private String contentType;

    @Column(name = "tamano_bytes", nullable = false)
    private long tamanoBytes;

    @JdbcTypeCode(SqlTypes.VARBINARY)
    @Column(nullable = false, length = 2_000_000)
    private byte[] datos;

    @Column(name = "actualizado_en", nullable = false)
    private LocalDateTime actualizadoEn;

    public EdificioFoto() {
    }

    public EdificioFoto(Edificio edificio, String nombreOriginal, String contentType, byte[] datos) {
        this.edificio = edificio;
        this.nombreOriginal = nombreOriginal;
        this.contentType = contentType;
        this.datos = datos;
        this.tamanoBytes = datos != null ? datos.length : 0;
    }

    @PrePersist
    @PreUpdate
    protected void onSave() {
        this.actualizadoEn = LocalDateTime.now();
        this.tamanoBytes = this.datos != null ? this.datos.length : 0;
    }

    public Long getId() {
        return id;
    }

    public String getNombreOriginal() {
        return nombreOriginal;
    }

    public void setNombreOriginal(String nombreOriginal) {
        this.nombreOriginal = nombreOriginal;
    }

    public String getContentType() {
        return contentType;
    }

    public void setContentType(String contentType) {
        this.contentType = contentType;
    }

    public long getTamanoBytes() {
        return tamanoBytes;
    }

    public byte[] getDatos() {
        return datos;
    }

    public void setDatos(byte[] datos) {
        this.datos = datos;
        this.tamanoBytes = datos != null ? datos.length : 0;
    }

    public LocalDateTime getActualizadoEn() {
        return actualizadoEn;
    }
}
