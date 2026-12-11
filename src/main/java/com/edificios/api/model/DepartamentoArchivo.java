package com.edificios.api.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "departamento_archivos",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_depto_archivo_tipo",
                columnNames = {"id_departamento", "tipo"}
        )
)
public class DepartamentoArchivo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_departamento", nullable = false)
    private Departamento departamento;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoArchivoDepartamento tipo;

    @Column(name = "nombre_original", nullable = false, length = 180)
    private String nombreOriginal;

    @Column(name = "content_type", nullable = false, length = 100)
    private String contentType;

    @Column(name = "tamano_bytes", nullable = false)
    private long tamanoBytes;

    // VARBINARY mapea a BYTEA en PostgreSQL (sin OID) y VARBINARY en H2
    @JdbcTypeCode(SqlTypes.VARBINARY)
    @Column(nullable = false, length = 5_000_000)
    private byte[] datos;

    @Column(name = "actualizado_en", nullable = false)
    private LocalDateTime actualizadoEn;

    public DepartamentoArchivo() {
    }

    public DepartamentoArchivo(
            Departamento departamento,
            TipoArchivoDepartamento tipo,
            String nombreOriginal,
            String contentType,
            byte[] datos
    ) {
        this.departamento = departamento;
        this.tipo = tipo;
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

    public Departamento getDepartamento() {
        return departamento;
    }

    public TipoArchivoDepartamento getTipo() {
        return tipo;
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
