package com.edificios.api.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "logs_actividad",
        indexes = {
                @Index(name = "idx_logs_modulo", columnList = "modulo"),
                @Index(name = "idx_logs_fecha", columnList = "fecha_hora")
        }
)
public class RegistroLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 30)
    private String modulo;

    @Column(nullable = false, length = 40)
    private String accion;

    @Column(name = "entidad_id")
    private Long entidadId;

    @Column(nullable = false, length = 160)
    private String referencia;

    @Column(nullable = false, length = 500)
    private String detalle;

    @Column(nullable = false, length = 15)
    private String nivel;

    @Column(name = "fecha_hora", nullable = false, updatable = false)
    private LocalDateTime fechaHora;

    public RegistroLog() {
    }

    public RegistroLog(
            String modulo,
            String accion,
            Long entidadId,
            String referencia,
            String detalle,
            String nivel
    ) {
        this.modulo = modulo;
        this.accion = accion;
        this.entidadId = entidadId;
        this.referencia = referencia;
        this.detalle = detalle;
        this.nivel = nivel;
    }

    @PrePersist
    protected void onCreate() {
        if (this.fechaHora == null) {
            this.fechaHora = LocalDateTime.now();
        }
    }

    public Long getId() {
        return id;
    }

    public String getModulo() {
        return modulo;
    }

    public String getAccion() {
        return accion;
    }

    public Long getEntidadId() {
        return entidadId;
    }

    public String getReferencia() {
        return referencia;
    }

    public String getDetalle() {
        return detalle;
    }

    public String getNivel() {
        return nivel;
    }

    public LocalDateTime getFechaHora() {
        return fechaHora;
    }
}
