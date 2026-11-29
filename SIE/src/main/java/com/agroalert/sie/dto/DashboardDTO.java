package com.agroalert.sie.dto;

import com.agroalert.sie.modelo.EstadoOrden;
import com.agroalert.sie.modelo.OrdenTrabajo;
import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class DashboardDTO {
    private List<IndicadorEquipoDTO> indicadores = new ArrayList<>();
    private Map<EstadoOrden, Long> conteoPorEstado = new EnumMap<>(EstadoOrden.class);
    private List<IndicadorEquipoDTO> equiposMasFallas = new ArrayList<>();
    private Map<YearMonth, BigDecimal> costosPorMes = new LinkedHashMap<>();
    private List<OrdenTrabajo> ordenesVencidas = new ArrayList<>();

    public List<IndicadorEquipoDTO> getIndicadores() { return indicadores; }
    public void setIndicadores(List<IndicadorEquipoDTO> indicadores) { this.indicadores = indicadores; }
    public Map<EstadoOrden, Long> getConteoPorEstado() { return conteoPorEstado; }
    public void setConteoPorEstado(Map<EstadoOrden, Long> conteoPorEstado) { this.conteoPorEstado = conteoPorEstado; }
    public List<IndicadorEquipoDTO> getEquiposMasFallas() { return equiposMasFallas; }
    public void setEquiposMasFallas(List<IndicadorEquipoDTO> equiposMasFallas) { this.equiposMasFallas = equiposMasFallas; }
    public Map<YearMonth, BigDecimal> getCostosPorMes() { return costosPorMes; }
    public void setCostosPorMes(Map<YearMonth, BigDecimal> costosPorMes) { this.costosPorMes = costosPorMes; }
    public List<OrdenTrabajo> getOrdenesVencidas() { return ordenesVencidas; }
    public void setOrdenesVencidas(List<OrdenTrabajo> ordenesVencidas) { this.ordenesVencidas = ordenesVencidas; }
}
