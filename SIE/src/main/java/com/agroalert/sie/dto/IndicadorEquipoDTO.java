package com.agroalert.sie.dto;

import java.math.BigDecimal;

public class IndicadorEquipoDTO {
    private Long equipoId;
    private String codigoEquipo;
    private String nombreEquipo;
    private BigDecimal horasPeriodo;
    private BigDecimal horasParada;
    private long cantidadCorrectivas;
    private BigDecimal disponibilidadPorcentaje;
    private BigDecimal mttr;
    private BigDecimal mtbf;
    private BigDecimal costoAcumulado;

    public IndicadorEquipoDTO() {}
    public IndicadorEquipoDTO(Long equipoId, String codigoEquipo, String nombreEquipo, BigDecimal horasPeriodo,
                              BigDecimal horasParada, long cantidadCorrectivas, BigDecimal disponibilidadPorcentaje,
                              BigDecimal mttr, BigDecimal mtbf, BigDecimal costoAcumulado) {
        this.equipoId = equipoId; this.codigoEquipo = codigoEquipo; this.nombreEquipo = nombreEquipo;
        this.horasPeriodo = horasPeriodo; this.horasParada = horasParada; this.cantidadCorrectivas = cantidadCorrectivas;
        this.disponibilidadPorcentaje = disponibilidadPorcentaje; this.mttr = mttr; this.mtbf = mtbf;
        this.costoAcumulado = costoAcumulado;
    }
    public Long getEquipoId() { return equipoId; } public void setEquipoId(Long equipoId) { this.equipoId = equipoId; }
    public String getCodigoEquipo() { return codigoEquipo; } public void setCodigoEquipo(String codigoEquipo) { this.codigoEquipo = codigoEquipo; }
    public String getNombreEquipo() { return nombreEquipo; } public void setNombreEquipo(String nombreEquipo) { this.nombreEquipo = nombreEquipo; }
    public BigDecimal getHorasPeriodo() { return horasPeriodo; } public void setHorasPeriodo(BigDecimal horasPeriodo) { this.horasPeriodo = horasPeriodo; }
    public BigDecimal getHorasParada() { return horasParada; } public void setHorasParada(BigDecimal horasParada) { this.horasParada = horasParada; }
    public long getCantidadCorrectivas() { return cantidadCorrectivas; } public void setCantidadCorrectivas(long cantidadCorrectivas) { this.cantidadCorrectivas = cantidadCorrectivas; }
    public BigDecimal getDisponibilidadPorcentaje() { return disponibilidadPorcentaje; } public void setDisponibilidadPorcentaje(BigDecimal disponibilidadPorcentaje) { this.disponibilidadPorcentaje = disponibilidadPorcentaje; }
    public BigDecimal getMttr() { return mttr; } public void setMttr(BigDecimal mttr) { this.mttr = mttr; }
    public BigDecimal getMtbf() { return mtbf; } public void setMtbf(BigDecimal mtbf) { this.mtbf = mtbf; }
    public BigDecimal getCostoAcumulado() { return costoAcumulado; } public void setCostoAcumulado(BigDecimal costoAcumulado) { this.costoAcumulado = costoAcumulado; }
}
