package com.agroalert.sie.dto;

import com.agroalert.sie.modelo.Criticidad;
import com.agroalert.sie.modelo.Equipo;
import com.agroalert.sie.modelo.EstadoEquipo;
import com.agroalert.sie.modelo.TipoEquipo;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public class EquipoForm {

    private Long id;

    @NotBlank(message = "El código es obligatorio")
    @Size(max = 50, message = "El código no puede superar 50 caracteres")
    private String codigo;

    @NotBlank(message = "El nombre es obligatorio")
    @Size(max = 150, message = "El nombre no puede superar 150 caracteres")
    private String nombre;

    @NotNull(message = "El tipo de equipo es obligatorio")
    private TipoEquipo tipo;

    @NotBlank(message = "La ubicación es obligatoria")
    @Size(max = 150, message = "La ubicación no puede superar 150 caracteres")
    private String ubicacion;

    @NotNull(message = "La criticidad es obligatoria")
    private Criticidad criticidad;

    @NotNull(message = "El estado es obligatorio")
    private EstadoEquipo estado;

    @NotNull(message = "Las horas de uso son obligatorias")
    @DecimalMin(value = "0.0", inclusive = true, message = "Las horas de uso deben ser mayores o iguales a 0")
    private BigDecimal horasUso = BigDecimal.ZERO;

    public EquipoForm() {
    }

    public EquipoForm(Long id, String codigo, String nombre, TipoEquipo tipo, String ubicacion, Criticidad criticidad, EstadoEquipo estado, BigDecimal horasUso) {
        this.id = id;
        this.codigo = codigo;
        this.nombre = nombre;
        this.tipo = tipo;
        this.ubicacion = ubicacion;
        this.criticidad = criticidad;
        this.estado = estado;
        this.horasUso = (horasUso != null) ? horasUso : BigDecimal.ZERO;
    }

    public static EquipoForm fromEntity(Equipo equipo) {
        return new EquipoForm(
                equipo.getId(),
                equipo.getCodigo(),
                equipo.getNombre(),
                equipo.getTipo(),
                equipo.getUbicacion(),
                equipo.getCriticidad(),
                equipo.getEstado(),
                equipo.getHorasUso()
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

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public TipoEquipo getTipo() {
        return tipo;
    }

    public void setTipo(TipoEquipo tipo) {
        this.tipo = tipo;
    }

    public String getUbicacion() {
        return ubicacion;
    }

    public void setUbicacion(String ubicacion) {
        this.ubicacion = ubicacion;
    }

    public Criticidad getCriticidad() {
        return criticidad;
    }

    public void setCriticidad(Criticidad criticidad) {
        this.criticidad = criticidad;
    }

    public EstadoEquipo getEstado() {
        return estado;
    }

    public void setEstado(EstadoEquipo estado) {
        this.estado = estado;
    }

    public BigDecimal getHorasUso() {
        return horasUso;
    }

    public void setHorasUso(BigDecimal horasUso) {
        this.horasUso = horasUso;
    }
}
