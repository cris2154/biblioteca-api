package com.edificios.api.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "edificios")
public class Edificio {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_edificio")
    private Long idEdificio;

    @Column(nullable = false, unique = true, length = 180)
    private String direccion;
    @Column( length = 180)
    private String Distrito;

    @Column(nullable = false, length = 25)
    private String telefono;

    @Column(nullable = false, length = 120)
    private String encargado;

    @Column(name = "cantidad_departamentos", nullable = false)
    private Integer cantidadDepartamentos;

    @Column(name = "creado_en", nullable = false, updatable = false)
    private LocalDateTime creadoEn;

    @OneToMany(mappedBy = "edificio", fetch = FetchType.LAZY)
    private List<Departamento> departamentos = new ArrayList<>();

    public Edificio() {
    }

    public Edificio(String direccion, String telefono, String encargado, Integer cantidadDepartamentos) {
        this.direccion = direccion;
        this.telefono = telefono;
        this.encargado = encargado;
        this.cantidadDepartamentos = cantidadDepartamentos;
    }

    @PrePersist
    protected void onCreate() {
        this.creadoEn = LocalDateTime.now();
    }

    public Long getIdEdificio() {
        return idEdificio;
    }

    public String getDireccion() {
        return direccion;
    }

    public void setDireccion(String direccion) {
        this.direccion = direccion;
    }

    public String getTelefono() {
        return telefono;
    }

    public void setTelefono(String telefono) {
        this.telefono = telefono;
    }

    public String getEncargado() {
        return encargado;
    }

    public void setEncargado(String encargado) {
        this.encargado = encargado;
    }

    public Integer getCantidadDepartamentos() {
        return cantidadDepartamentos;
    }

    public void setCantidadDepartamentos(Integer cantidadDepartamentos) {
        this.cantidadDepartamentos = cantidadDepartamentos;
    }

    public LocalDateTime getCreadoEn() {
        return creadoEn;
    }

    public List<Departamento> getDepartamentos() {
        return departamentos;
    }

    public String getDistrito() {
        return Distrito;
    }
}
