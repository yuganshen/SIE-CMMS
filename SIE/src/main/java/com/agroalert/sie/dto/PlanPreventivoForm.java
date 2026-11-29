package com.agroalert.sie.dto;

import com.agroalert.sie.modelo.Prioridad;
import com.agroalert.sie.modelo.TipoRegla;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.time.LocalDate;

public class PlanPreventivoForm {
    private Long id;
    @NotNull(message = "El equipo es obligatorio")
    private Long equipoId;
    @NotBlank(message = "La descripción es obligatoria")
    private String descripcion;
    @NotNull(message = "El tipo de regla es obligatorio")
    private TipoRegla tipoRegla;
    @NotNull(message = "La frecuencia es obligatoria")
    @Positive(message = "La frecuencia debe ser mayor que cero")
    private Integer frecuencia;
    @NotNull(message = "La prioridad es obligatoria")
    private Prioridad prioridad;
    private LocalDate fechaProxima;
    private BigDecimal horasProximas;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getEquipoId() { return equipoId; }
    public void setEquipoId(Long equipoId) { this.equipoId = equipoId; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public TipoRegla getTipoRegla() { return tipoRegla; }
    public void setTipoRegla(TipoRegla tipoRegla) { this.tipoRegla = tipoRegla; }
    public Integer getFrecuencia() { return frecuencia; }
    public void setFrecuencia(Integer frecuencia) { this.frecuencia = frecuencia; }
    public Prioridad getPrioridad() { return prioridad; }
    public void setPrioridad(Prioridad prioridad) { this.prioridad = prioridad; }
    public LocalDate getFechaProxima() { return fechaProxima; }
    public void setFechaProxima(LocalDate fechaProxima) { this.fechaProxima = fechaProxima; }
    public BigDecimal getHorasProximas() { return horasProximas; }
    public void setHorasProximas(BigDecimal horasProximas) { this.horasProximas = horasProximas; }
}
