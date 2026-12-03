package com.agroalert.sie.controlador;

import com.agroalert.sie.dto.DashboardDTO;
import com.agroalert.sie.dto.FiltroReporteForm;
import com.agroalert.sie.dto.IndicadorEquipoDTO;
import com.agroalert.sie.modelo.EstadoOrden;
import com.agroalert.sie.modelo.Rol;
import com.agroalert.sie.modelo.TipoMantenimiento;
import com.agroalert.sie.seguridad.RolesPermitidos;
import com.agroalert.sie.servicio.EquipoService;
import com.agroalert.sie.servicio.IndicadorService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestParam;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Controller
@RolesPermitidos({Rol.PLANNER, Rol.SUPERVISOR})
public class ReporteController {
    private static final Locale LOCALE_ES = Locale.forLanguageTag("es");
    private static final DateTimeFormatter FORMATO_MES_LARGO = DateTimeFormatter.ofPattern("MMMM yyyy", LOCALE_ES);
    private static final DateTimeFormatter FORMATO_MES_CORTO = DateTimeFormatter.ofPattern("MMM", LOCALE_ES);

    private final IndicadorService indicadorService;
    private final EquipoService equipoService;

    public ReporteController(IndicadorService indicadorService, EquipoService equipoService) {
        this.indicadorService = indicadorService;
        this.equipoService = equipoService;
    }

    @GetMapping("/dashboard")
    public String dashboard(@RequestParam(required = false) String periodo,
                            @RequestParam(required = false) TipoMantenimiento tipo,
                            Model model) {
        YearMonth mesSeleccionado = parsearPeriodo(periodo);
        LocalDate fechaDesde = mesSeleccionado.atDay(1);
        LocalDate fechaHasta = mesSeleccionado.atEndOfMonth();

        DashboardDTO dashboard = indicadorService.construirDashboard(fechaDesde, fechaHasta, tipo);
        List<IndicadorEquipoDTO> indicadores = dashboard.getIndicadores();

        BigDecimal disponibilidad = BigDecimal.ZERO;
        BigDecimal mttr = BigDecimal.ZERO;
        BigDecimal mtbf = BigDecimal.ZERO;
        BigDecimal costo = BigDecimal.ZERO;
        int cantidadDisponibilidad = 0;
        int cantidadMttr = 0;
        int cantidadMtbf = 0;
        for (IndicadorEquipoDTO indicador : indicadores) {
            if (indicador.getDisponibilidadPorcentaje() != null) {
                disponibilidad = disponibilidad.add(indicador.getDisponibilidadPorcentaje());
                cantidadDisponibilidad++;
            }
            if (indicador.getMttr() != null) {
                mttr = mttr.add(indicador.getMttr());
                cantidadMttr++;
            }
            if (indicador.getMtbf() != null) {
                mtbf = mtbf.add(indicador.getMtbf());
                cantidadMtbf++;
            }
            if (indicador.getCostoAcumulado() != null) {
                costo = costo.add(indicador.getCostoAcumulado());
            }
        }
        BigDecimal promedioDisponibilidad = cantidadDisponibilidad == 0
                ? BigDecimal.ZERO
                : disponibilidad.divide(BigDecimal.valueOf(cantidadDisponibilidad), 2, RoundingMode.HALF_UP);
        BigDecimal promedioMttr = cantidadMttr == 0
                ? null
                : mttr.divide(BigDecimal.valueOf(cantidadMttr), 2, RoundingMode.HALF_UP);
        BigDecimal promedioMtbf = cantidadMtbf == 0
                ? null
                : mtbf.divide(BigDecimal.valueOf(cantidadMtbf), 2, RoundingMode.HALF_UP);

        long maxEstados = dashboard.getConteoPorEstado().values().stream().mapToLong(Long::longValue).max().orElse(0L);
        long maxFallas = dashboard.getEquiposMasFallas().stream().mapToLong(IndicadorEquipoDTO::getCantidadCorrectivas).max().orElse(0L);

        List<String> costosLabels = new ArrayList<>();
        List<Double> costosValores = new ArrayList<>();
        dashboard.getCostosPorMes().forEach((mes, valor) -> {
            costosLabels.add(mes.format(FORMATO_MES_CORTO));
            costosValores.add(valor.divide(BigDecimal.valueOf(1000), 2, RoundingMode.HALF_UP).doubleValue());
        });

        Map<Long, Long> atrasos = new LinkedHashMap<>();
        dashboard.getOrdenesVencidas().forEach(orden ->
                atrasos.put(orden.getId(), ChronoUnit.DAYS.between(orden.getFechaProgramada(), LocalDate.now())));

        Map<String, String> periodosDisponibles = construirPeriodosDisponibles(mesSeleccionado);

        model.addAttribute("dashboard", dashboard);
        model.addAttribute("periodos", periodosDisponibles);
        model.addAttribute("periodoSeleccionado", mesSeleccionado.toString());
        model.addAttribute("tipoSeleccionado", tipo);
        model.addAttribute("fechaDesde", fechaDesde);
        model.addAttribute("fechaHasta", fechaHasta);
        model.addAttribute("periodo", mesSeleccionado.toString());
        model.addAttribute("filtroTipo", tipo == null ? "" : tipo.name());
        model.addAttribute("tipos", TipoMantenimiento.values());
        model.addAttribute("estados", EstadoOrden.values());
        model.addAttribute("disponibilidadPromedio", promedioDisponibilidad);
        model.addAttribute("mttrPromedio", promedioMttr);
        model.addAttribute("mtbfPromedio", promedioMtbf);
        model.addAttribute("costoTotal", costo);
        model.addAttribute("maxEstados", maxEstados);
        model.addAttribute("maxFallas", maxFallas);
        model.addAttribute("costosLabels", costosLabels);
        model.addAttribute("costosValores", costosValores);
        model.addAttribute("atrasos", atrasos);
        return "reportes/dashboard";
    }

    @GetMapping("/reportes")
    public String reportes(@ModelAttribute("filtro") FiltroReporteForm filtro, Model model) {
        if (filtro.getFechaDesde() == null) filtro.setFechaDesde(LocalDate.now().withDayOfMonth(1));
        if (filtro.getFechaHasta() == null) filtro.setFechaHasta(LocalDate.now());
        List<IndicadorEquipoDTO> indicadores = indicadorService.calcularIndicadores(
                filtro.getFechaDesde(), filtro.getFechaHasta(), filtro.getEquipoId(), filtro.getTipo());
        long totalCerradas = indicadorService.contarOrdenesCerradas(
                filtro.getFechaDesde(), filtro.getFechaHasta(), filtro.getEquipoId(), filtro.getTipo());
        BigDecimal disponibilidad = BigDecimal.ZERO;
        BigDecimal mttr = BigDecimal.ZERO;
        BigDecimal mtbf = BigDecimal.ZERO;
        BigDecimal costo = BigDecimal.ZERO;
        int cantidadDisponibilidad = 0;
        int cantidadMttr = 0;
        int cantidadMtbf = 0;
        for (IndicadorEquipoDTO indicador : indicadores) {
            if (indicador.getDisponibilidadPorcentaje() != null) {
                disponibilidad = disponibilidad.add(indicador.getDisponibilidadPorcentaje());
                cantidadDisponibilidad++;
            }
            if (indicador.getMttr() != null) {
                mttr = mttr.add(indicador.getMttr());
                cantidadMttr++;
            }
            if (indicador.getMtbf() != null) {
                mtbf = mtbf.add(indicador.getMtbf());
                cantidadMtbf++;
            }
            if (indicador.getCostoAcumulado() != null) {
                costo = costo.add(indicador.getCostoAcumulado());
            }
        }
        model.addAttribute("indicadores", indicadores);
        model.addAttribute("totalOrdenesCerradas", totalCerradas);
        model.addAttribute("disponibilidadGlobal", cantidadDisponibilidad == 0
                ? BigDecimal.ZERO
                : disponibilidad.divide(BigDecimal.valueOf(cantidadDisponibilidad), 2, RoundingMode.HALF_UP));
        model.addAttribute("mttrPromedio", cantidadMttr == 0
                ? null
                : mttr.divide(BigDecimal.valueOf(cantidadMttr), 2, RoundingMode.HALF_UP));
        model.addAttribute("mtbfPromedio", cantidadMtbf == 0
                ? null
                : mtbf.divide(BigDecimal.valueOf(cantidadMtbf), 2, RoundingMode.HALF_UP));
        model.addAttribute("costoTotalPeriodo", costo);
        model.addAttribute("equipos", equipoService.listarActivos());
        model.addAttribute("tipos", TipoMantenimiento.values());
        return "reportes/lista";
    }

    @GetMapping("/reportes/exportar.csv")
    public void exportarCsv(@ModelAttribute("filtro") FiltroReporteForm filtro, HttpServletResponse response) throws IOException {
        LocalDate desde = filtro.getFechaDesde() != null ? filtro.getFechaDesde() : LocalDate.now().minusMonths(6).withDayOfMonth(1);
        LocalDate hasta = filtro.getFechaHasta() != null ? filtro.getFechaHasta() : LocalDate.now();
        response.setContentType("text/csv; charset=UTF-8");
        response.setHeader("Content-Disposition", "attachment; filename=\"reporte-mantenimiento.csv\"");
        List<IndicadorEquipoDTO> datos = indicadorService.calcularIndicadores(desde, hasta, filtro.getEquipoId(), filtro.getTipo());
        var out = response.getWriter();
        out.write("\uFEFF");
        out.write("Codigo,Nombre,Horas periodo,Horas parada,Correctivas,Disponibilidad %,MTTR,MTBF,Costo acumulado (S/)\n");
        for (IndicadorEquipoDTO d : datos) {
            out.write(csv(d.getCodigoEquipo()) + "," + csv(d.getNombreEquipo()) + "," + d.getHorasPeriodo() + "," + d.getHorasParada() + "," + d.getCantidadCorrectivas() + "," + d.getDisponibilidadPorcentaje() + "," + texto(d.getMttr()) + "," + texto(d.getMtbf()) + "," + d.getCostoAcumulado() + "\n");
        }
        out.flush();
    }

    private YearMonth parsearPeriodo(String periodo) {
        if (periodo == null || periodo.isBlank()) {
            return YearMonth.now();
        }
        try {
            return YearMonth.parse(periodo.trim());
        } catch (DateTimeParseException ex) {
            return YearMonth.now();
        }
    }

    private Map<String, String> construirPeriodosDisponibles(YearMonth mesSeleccionado) {
        Map<String, String> periodos = new LinkedHashMap<>();
        YearMonth actual = YearMonth.now();
        for (int i = 0; i < 12; i++) {
            YearMonth ym = actual.minusMonths(i);
            periodos.put(ym.toString(), formatearMes(ym));
        }
        if (!periodos.containsKey(mesSeleccionado.toString())) {
            periodos.put(mesSeleccionado.toString(), formatearMes(mesSeleccionado));
        }
        return periodos;
    }

    private String formatearMes(YearMonth ym) {
        String texto = ym.format(FORMATO_MES_LARGO);
        if (texto.isEmpty()) return ym.toString();
        return texto.substring(0, 1).toUpperCase(LOCALE_ES) + texto.substring(1);
    }

    private String texto(Object valor) {
        return valor == null ? "" : valor.toString();
    }

    private String csv(String valor) {
        if (valor == null) return "";
        return "\"" + valor.replace("\"", "\"\"") + "\"";
    }
}
