package com.agroalert.sie.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public class FinalizarOrdenForm {

    @NotNull(message = "Las horas trabajadas son obligatorias")
    @DecimalMin(value = "0.01", message = "Las horas trabajadas deben ser mayores a cero")
    private BigDecimal horasTrabajadas;

    @NotNull(message = "Las horas de parada son obligatorias")
    @DecimalMin(value = "0.00", message = "Las horas de parada no pueden ser negativas")
    private BigDecimal horasParada;

    @Size(max = 1000, message = "Las observaciones no pueden superar 1000 caracteres")
    private String observaciones;

    public FinalizarOrdenForm() {
    }

    public FinalizarOrdenForm(BigDecimal horasTrabajadas, BigDecimal horasParada, String observaciones) {
        this.horasTrabajadas = horasTrabajadas;
        this.horasParada = horasParada;
        this.observaciones = observaciones;
    }

    public BigDecimal getHorasTrabajadas() {
        return horasTrabajadas;
    }

    public void setHorasTrabajadas(BigDecimal horasTrabajadas) {
        this.horasTrabajadas = horasTrabajadas;
    }

    public BigDecimal getHorasParada() {
        return horasParada;
    }

    public void setHorasParada(BigDecimal horasParada) {
        this.horasParada = horasParada;
    }

    public String getObservaciones() {
        return observaciones;
    }

    public void setObservaciones(String observaciones) {
        this.observaciones = observaciones;
    }
}
