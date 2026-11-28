package com.agroalert.sie.modelo;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "planes_preventivos")
public class PlanPreventivo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "equipo_id", nullable = false)
    private Equipo equipo;

    @Column(nullable = false, length = 255)
    private String descripcion;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoRegla tipoRegla;

    @Column(nullable = false)
    private Integer frecuencia;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Prioridad prioridad;

    @Column
    private LocalDate fechaProxima;

    @Column(precision = 12, scale = 2)
    private BigDecimal horasProximas;

    @Column(nullable = false)
    private boolean activo = true;

    public PlanPreventivo() {
    }

    public PlanPreventivo(Equipo equipo, String descripcion, TipoRegla tipoRegla, Integer frecuencia, Prioridad prioridad, LocalDate fechaProxima, BigDecimal horasProximas, boolean activo) {
        this.equipo = equipo;
        this.descripcion = descripcion;
        this.tipoRegla = tipoRegla;
        this.frecuencia = frecuencia;
        this.prioridad = prioridad;
        this.fechaProxima = fechaProxima;
        this.horasProximas = horasProximas;
        this.activo = activo;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Equipo getEquipo() {
        return equipo;
    }

    public void setEquipo(Equipo equipo) {
        this.equipo = equipo;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public TipoRegla getTipoRegla() {
        return tipoRegla;
    }

    public void setTipoRegla(TipoRegla tipoRegla) {
        this.tipoRegla = tipoRegla;
    }

    public Integer getFrecuencia() {
        return frecuencia;
    }

    public void setFrecuencia(Integer frecuencia) {
        this.frecuencia = frecuencia;
    }

    public Prioridad getPrioridad() {
        return prioridad;
    }

    public void setPrioridad(Prioridad prioridad) {
        this.prioridad = prioridad;
    }

    public LocalDate getFechaProxima() {
        return fechaProxima;
    }

    public void setFechaProxima(LocalDate fechaProxima) {
        this.fechaProxima = fechaProxima;
    }

    public BigDecimal getHorasProximas() {
        return horasProximas;
    }

    public void setHorasProximas(BigDecimal horasProximas) {
        this.horasProximas = horasProximas;
    }

    public boolean isActivo() {
        return activo;
    }

    public void setActivo(boolean activo) {
        this.activo = activo;
    }
}
