package com.agroalert.sie.dto;

import com.agroalert.sie.modelo.Repuesto;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public class RepuestoForm {

    private Long id;

    @NotBlank(message = "El código es obligatorio")
    @Size(max = 50, message = "El código no puede superar 50 caracteres")
    private String codigo;

    @NotBlank(message = "La descripción es obligatoria")
    @Size(max = 200, message = "La descripción no puede superar 200 caracteres")
    private String descripcion;

    @NotBlank(message = "La unidad es obligatoria")
    @Size(max = 20, message = "La unidad no puede superar 20 caracteres")
    private String unidad;

    @NotNull(message = "El costo unitario es obligatorio")
    @DecimalMin(value = "0.01", inclusive = true, message = "El costo unitario debe ser mayor a 0")
    private BigDecimal costoUnitario;

    public RepuestoForm() {
    }

    public RepuestoForm(Long id, String codigo, String descripcion, String unidad, BigDecimal costoUnitario) {
        this.id = id;
        this.codigo = codigo;
        this.descripcion = descripcion;
        this.unidad = unidad;
        this.costoUnitario = costoUnitario;
    }

    public static RepuestoForm fromEntity(Repuesto repuesto) {
        return new RepuestoForm(
                repuesto.getId(),
                repuesto.getCodigo(),
                repuesto.getDescripcion(),
                repuesto.getUnidad(),
                repuesto.getCostoUnitario()
        );
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCodigo() {
        return codigo;
    }

    public void setCodigo(String codigo) {
        this.codigo = codigo;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public String getUnidad() {
        return unidad;
    }

    public void setUnidad(String unidad) {
        this.unidad = unidad;
    }

    public BigDecimal getCostoUnitario() {
        return costoUnitario;
    }

    public void setCostoUnitario(BigDecimal costoUnitario) {
        this.costoUnitario = costoUnitario;
    }
}
