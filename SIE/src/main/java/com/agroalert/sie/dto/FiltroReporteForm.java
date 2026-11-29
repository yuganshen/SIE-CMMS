package com.agroalert.sie.dto;

import com.agroalert.sie.modelo.TipoMantenimiento;
import java.time.LocalDate;

public class FiltroReporteForm {
    private LocalDate fechaDesde;
    private LocalDate fechaHasta;
    private Long equipoId;
    private TipoMantenimiento tipo;

    public LocalDate getFechaDesde() { return fechaDesde; }
    public void setFechaDesde(LocalDate fechaDesde) { this.fechaDesde = fechaDesde; }
    public LocalDate getFechaHasta() { return fechaHasta; }
    public void setFechaHasta(LocalDate fechaHasta) { this.fechaHasta = fechaHasta; }
    public Long getEquipoId() { return equipoId; }
    public void setEquipoId(Long equipoId) { this.equipoId = equipoId; }
    public TipoMantenimiento getTipo() { return tipo; }
    public void setTipo(TipoMantenimiento tipo) { this.tipo = tipo; }
}
