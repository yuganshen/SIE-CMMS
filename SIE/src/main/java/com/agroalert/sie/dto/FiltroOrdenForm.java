package com.agroalert.sie.dto;

import com.agroalert.sie.modelo.EstadoOrden;
import com.agroalert.sie.modelo.Prioridad;
import com.agroalert.sie.modelo.TipoMantenimiento;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

public class FiltroOrdenForm {

    private EstadoOrden estado;
    private TipoMantenimiento tipo;
    private Prioridad prioridad;
    private Long equipoId;
    private Long tecnicoId;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fechaDesde;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fechaHasta;

    public FiltroOrdenForm() {
    }

    public FiltroOrdenForm(EstadoOrden estado, TipoMantenimiento tipo, Prioridad prioridad, Long equipoId, Long tecnicoId, LocalDate fechaDesde, LocalDate fechaHasta) {
        this.estado = estado;
        this.tipo = tipo;
        this.prioridad = prioridad;
        this.equipoId = equipoId;
        this.tecnicoId = tecnicoId;
        this.fechaDesde = fechaDesde;
        this.fechaHasta = fechaHasta;
    }

    public EstadoOrden getEstado() {
        return estado;
    }

    public void setEstado(EstadoOrden estado) {
        this.estado = estado;
    }

    public TipoMantenimiento getTipo() {
        return tipo;
    }

    public void setTipo(TipoMantenimiento tipo) {
        this.tipo = tipo;
    }

    public Prioridad getPrioridad() {
        return prioridad;
    }

    public void setPrioridad(Prioridad prioridad) {
        this.prioridad = prioridad;
    }

    public Long getEquipoId() {
        return equipoId;
    }

    public void setEquipoId(Long equipoId) {
        this.equipoId = equipoId;
    }

    public Long getTecnicoId() {
        return tecnicoId;
    }

    public void setTecnicoId(Long tecnicoId) {
        this.tecnicoId = tecnicoId;
    }

    public LocalDate getFechaDesde() {
        return fechaDesde;
    }

    public void setFechaDesde(LocalDate fechaDesde) {
        this.fechaDesde = fechaDesde;
    }

    public LocalDate getFechaHasta() {
        return fechaHasta;
    }

    public void setFechaHasta(LocalDate fechaHasta) {
        this.fechaHasta = fechaHasta;
    }
}
