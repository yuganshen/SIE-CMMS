package com.agroalert.sie.controlador;

import com.agroalert.sie.dto.FiltroReporteForm;
import com.agroalert.sie.dto.IndicadorEquipoDTO;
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

import java.io.IOException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Controller
@RolesPermitidos({Rol.PLANNER, Rol.SUPERVISOR})
public class ReporteController {
    private final IndicadorService indicadorService;
    private final EquipoService equipoService;

    public ReporteController(IndicadorService indicadorService, EquipoService equipoService) {
        this.indicadorService = indicadorService; this.equipoService = equipoService;
    }

    @GetMapping("/dashboard")
    public String dashboard(@org.springframework.web.bind.annotation.RequestParam(required = false) String periodo,
                            @org.springframework.web.bind.annotation.RequestParam(required = false) TipoMantenimiento tipo,
                            Model model) {
        YearMonth mesSeleccionado = periodo != null && !periodo.isBlank()
                ? YearMonth.parse(periodo)
                : YearMonth.from(LocalDate.now());
        LocalDate desde = mesSeleccionado.atDay(1);
        LocalDate hasta = mesSeleccionado.atEndOfMonth();
        if (mesSeleccionado.equals(YearMonth.from(LocalDate.now()))) {
            hasta = LocalDate.now();
        }

        com.agroalert.sie.dto.DashboardDTO dashboard = indicadorService.construirDashboard(desde, hasta);
        List<IndicadorEquipoDTO> indicadores = tipo == null
                ? dashboard.getIndicadores()
                : indicadorService.calcularIndicadores(desde, hasta, null);

        BigDecimal disponibilidad = BigDecimal.ZERO;
        BigDecimal mttr = BigDecimal.ZERO;
        BigDecimal mtbf = BigDecimal.ZERO;
        BigDecimal costo = BigDecimal.ZERO;
        int cantidadDisponibilidad = 0, cantidadMttr = 0, cantidadMtbf = 0;
        for (IndicadorEquipoDTO indicador : indicadores) {
            if (indicador.getDisponibilidadPorcentaje() != null) { disponibilidad = disponibilidad.add(indicador.getDisponibilidadPorcentaje()); cantidadDisponibilidad++; }
            if (indicador.getMttr() != null) { mttr = mttr.add(indicador.getMttr()); cantidadMttr++; }
            if (indicador.getMtbf() != null) { mtbf = mtbf.add(indicador.getMtbf()); cantidadMtbf++; }
            if (indicador.getCostoAcumulado() != null) costo = costo.add(indicador.getCostoAcumulado());
        }
        BigDecimal promedioDisponibilidad = cantidadDisponibilidad == 0 ? BigDecimal.ZERO : disponibilidad.divide(BigDecimal.valueOf(cantidadDisponibilidad), 2, java.math.RoundingMode.HALF_UP);
        BigDecimal promedioMttr = cantidadMttr == 0 ? null : mttr.divide(BigDecimal.valueOf(cantidadMttr), 2, java.math.RoundingMode.HALF_UP);
        BigDecimal promedioMtbf = cantidadMtbf == 0 ? null : mtbf.divide(BigDecimal.valueOf(cantidadMtbf), 2, java.math.RoundingMode.HALF_UP);

        long maxEstados = dashboard.getConteoPorEstado().values().stream().mapToLong(Long::longValue).max().orElse(0L);
        long maxFallas = dashboard.getEquiposMasFallas().stream().mapToLong(IndicadorEquipoDTO::getCantidadCorrectivas).max().orElse(0L);
        List<String> costosLabels = new ArrayList<>();
        List<Double> costosValores = new ArrayList<>();
        dashboard.getCostosPorMes().forEach((mes, valor) -> {
            costosLabels.add(mes.format(DateTimeFormatter.ofPattern("MMM", java.util.Locale.forLanguageTag("es"))));
            costosValores.add(valor.divide(BigDecimal.valueOf(1000), 2, java.math.RoundingMode.HALF_UP).doubleValue());
        });
        Map<Long, Long> atrasos = new LinkedHashMap<>();
        dashboard.getOrdenesVencidas().forEach(orden -> atrasos.put(orden.getId(), ChronoUnit.DAYS.between(orden.getFechaProgramada(), LocalDate.now())));

        model.addAttribute("dashboard", dashboard);
        model.addAttribute("periodo", mesSeleccionado.toString());
        model.addAttribute("filtroTipo", tipo == null ? "" : tipo.name());
        model.addAttribute("tipos", TipoMantenimiento.values());
        model.addAttribute("estados", com.agroalert.sie.modelo.EstadoOrden.values());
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
        List<IndicadorEquipoDTO> indicadores = indicadorService.calcularIndicadores(filtro.getFechaDesde(), filtro.getFechaHasta(), filtro.getEquipoId());
        long totalCerradas = indicadorService.contarOrdenesCerradas(filtro.getFechaDesde(), filtro.getFechaHasta(), filtro.getEquipoId(), filtro.getTipo());
        BigDecimal disponibilidad = BigDecimal.ZERO;
        BigDecimal mttr = BigDecimal.ZERO;
        BigDecimal mtbf = BigDecimal.ZERO;
        BigDecimal costo = BigDecimal.ZERO;
        int cantidadDisponibilidad = 0;
        int cantidadMttr = 0;
        int cantidadMtbf = 0;
        for (IndicadorEquipoDTO indicador : indicadores) {
            if (indicador.getDisponibilidadPorcentaje() != null) { disponibilidad = disponibilidad.add(indicador.getDisponibilidadPorcentaje()); cantidadDisponibilidad++; }
            if (indicador.getMttr() != null) { mttr = mttr.add(indicador.getMttr()); cantidadMttr++; }
            if (indicador.getMtbf() != null) { mtbf = mtbf.add(indicador.getMtbf()); cantidadMtbf++; }
            if (indicador.getCostoAcumulado() != null) costo = costo.add(indicador.getCostoAcumulado());
        }
        model.addAttribute("indicadores", indicadores);
        model.addAttribute("totalOrdenesCerradas", totalCerradas);
        model.addAttribute("disponibilidadGlobal", cantidadDisponibilidad == 0 ? BigDecimal.ZERO : disponibilidad.divide(BigDecimal.valueOf(cantidadDisponibilidad), 2, java.math.RoundingMode.HALF_UP));
        model.addAttribute("mttrPromedio", cantidadMttr == 0 ? null : mttr.divide(BigDecimal.valueOf(cantidadMttr), 2, java.math.RoundingMode.HALF_UP));
        model.addAttribute("mtbfPromedio", cantidadMtbf == 0 ? null : mtbf.divide(BigDecimal.valueOf(cantidadMtbf), 2, java.math.RoundingMode.HALF_UP));
        model.addAttribute("costoTotalPeriodo", costo);
        model.addAttribute("equipos", equipoService.listarActivos()); model.addAttribute("tipos", TipoMantenimiento.values());
        return "reportes/lista";
    }

    @GetMapping("/reportes/exportar.csv")
    public void exportarCsv(@ModelAttribute("filtro") FiltroReporteForm filtro, HttpServletResponse response) throws IOException {
        LocalDate desde = filtro.getFechaDesde() != null ? filtro.getFechaDesde() : LocalDate.now().minusMonths(6).withDayOfMonth(1);
        LocalDate hasta = filtro.getFechaHasta() != null ? filtro.getFechaHasta() : LocalDate.now();
        response.setContentType("text/csv; charset=UTF-8");
        response.setHeader("Content-Disposition", "attachment; filename=\"reporte-mantenimiento.csv\"");
        List<IndicadorEquipoDTO> datos = indicadorService.calcularIndicadores(desde, hasta, filtro.getEquipoId());
        var out = response.getWriter();
        out.write("\uFEFF");
        out.write("Codigo,Nombre,Horas periodo,Horas parada,Correctivas,Disponibilidad %,MTTR,MTBF,Costo acumulado\n");
        for (IndicadorEquipoDTO d : datos) {
            out.write(csv(d.getCodigoEquipo()) + "," + csv(d.getNombreEquipo()) + "," + d.getHorasPeriodo() + "," + d.getHorasParada() + "," + d.getCantidadCorrectivas() + "," + d.getDisponibilidadPorcentaje() + "," + texto(d.getMttr()) + "," + texto(d.getMtbf()) + "," + d.getCostoAcumulado() + "\n");
        }
        out.flush();
    }

    private String texto(Object valor) { return valor == null ? "" : valor.toString(); }
    private String csv(String valor) { if (valor == null) return ""; return "\"" + valor.replace("\"", "\"\"") + "\""; }
}
