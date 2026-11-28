package com.agroalert.sie.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public class AgregarRepuestoForm {

    @NotNull(message = "El repuesto es obligatorio")
    private Long repuestoId;

    @NotNull(message = "La cantidad es obligatoria")
    @DecimalMin(value = "0.01", message = "La cantidad debe ser mayor a cero")
    private BigDecimal cantidad;

    public AgregarRepuestoForm() {
    }

    public AgregarRepuestoForm(Long repuestoId, BigDecimal cantidad) {
        this.repuestoId = repuestoId;
        this.cantidad = cantidad;
    }

    public Long getRepuestoId() {
        return repuestoId;
    }

    public void setRepuestoId(Long repuestoId) {
        this.repuestoId = repuestoId;
    }

    public BigDecimal getCantidad() {
        return cantidad;
    }

    public void setCantidad(BigDecimal cantidad) {
        this.cantidad = cantidad;
    }
}
