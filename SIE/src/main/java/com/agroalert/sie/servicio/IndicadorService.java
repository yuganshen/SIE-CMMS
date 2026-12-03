package com.agroalert.sie.servicio;

import com.agroalert.sie.dto.DashboardDTO;
import com.agroalert.sie.dto.IndicadorEquipoDTO;
import com.agroalert.sie.modelo.EstadoOrden;
import com.agroalert.sie.modelo.OrdenTrabajo;
import com.agroalert.sie.modelo.TipoMantenimiento;
import com.agroalert.sie.repositorio.EquipoRepository;
import com.agroalert.sie.repositorio.OrdenTrabajoRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
public class IndicadorService {
    private final OrdenTrabajoRepository ordenRepository;
    private final EquipoRepository equipoRepository;

    public IndicadorService(OrdenTrabajoRepository ordenRepository, EquipoRepository equipoRepository) {
        this.ordenRepository = ordenRepository;
        this.equipoRepository = equipoRepository;
    }

    @Transactional(readOnly = true)
    public List<IndicadorEquipoDTO> calcularIndicadores(LocalDate desde, LocalDate hasta, Long equipoId) {
        return calcularIndicadores(desde, hasta, equipoId, null);
    }

    @Transactional(readOnly = true)
    public List<IndicadorEquipoDTO> calcularIndicadores(LocalDate desde, LocalDate hasta, Long equipoId, TipoMantenimiento tipo) {
        if (desde == null) desde = hasta != null ? hasta.minusMonths(6).withDayOfMonth(1) : LocalDate.now().minusMonths(6).withDayOfMonth(1);
        if (hasta == null) hasta = LocalDate.now();
        if (hasta.isBefore(desde)) {
            LocalDate tmp = desde;
            desde = hasta;
            hasta = tmp;
        }
        LocalDate fechaDesde = desde;
        LocalDate fechaHasta = hasta;
        BigDecimal horasPeriodo = BigDecimal.valueOf(ChronoUnit.DAYS.between(fechaDesde, fechaHasta) + 1L).multiply(BigDecimal.valueOf(24));
        List<OrdenTrabajo> cerradas = ordenRepository.findCerradasEnPeriodo(fechaDesde, fechaHasta);
        Map<Long, List<OrdenTrabajo>> porEquipo = new LinkedHashMap<>();
        cerradas.stream()
                .filter(o -> equipoId == null || o.getEquipo().getId().equals(equipoId))
                .filter(o -> tipo == null || o.getTipo() == tipo)
                .forEach(o -> porEquipo.computeIfAbsent(o.getEquipo().getId(), k -> new ArrayList<>()).add(o));
        if (equipoId != null && porEquipo.isEmpty()) {
            equipoRepository.findById(equipoId).ifPresent(e -> porEquipo.put(e.getId(), new ArrayList<>()));
        }
        List<IndicadorEquipoDTO> resultado = new ArrayList<>();
        for (Map.Entry<Long, List<OrdenTrabajo>> entry : porEquipo.entrySet()) {
            var equipo = entry.getValue().isEmpty() ? equipoRepository.findById(entry.getKey()).orElse(null) : entry.getValue().get(0).getEquipo();
            if (equipo == null) continue;
            BigDecimal horasParada = BigDecimal.ZERO;
            BigDecimal sumaTrabajadasCorrectivas = BigDecimal.ZERO;
            long correctivas = 0;
            BigDecimal costo = BigDecimal.ZERO;
            for (OrdenTrabajo o : entry.getValue()) {
                if (o.getHorasParada() != null) horasParada = horasParada.add(o.getHorasParada());
                if (o.getCostoTotal() != null) costo = costo.add(o.getCostoTotal());
                if (o.getTipo() == TipoMantenimiento.CORRECTIVO) {
                    correctivas++;
                    if (o.getHorasTrabajadas() != null) sumaTrabajadasCorrectivas = sumaTrabajadasCorrectivas.add(o.getHorasTrabajadas());
                }
            }
            BigDecimal disponible = horasPeriodo.subtract(horasParada);
            BigDecimal disponibilidad = disponible.divide(horasPeriodo, 6, RoundingMode.HALF_UP)
                    .multiply(BigDecimal.valueOf(100))
                    .setScale(2, RoundingMode.HALF_UP);
            BigDecimal mttr = null;
            if (correctivas > 0) mttr = sumaTrabajadasCorrectivas.divide(BigDecimal.valueOf(correctivas), 2, RoundingMode.HALF_UP);
            BigDecimal mtbf = null;
            if (correctivas > 0) mtbf = disponible.divide(BigDecimal.valueOf(correctivas), 2, RoundingMode.HALF_UP);
            resultado.add(new IndicadorEquipoDTO(equipo.getId(), equipo.getCodigo(), equipo.getNombre(), horasPeriodo,
                    horasParada, correctivas, disponibilidad, mttr, mtbf, costo));
        }
        return resultado;
    }

    @Transactional(readOnly = true)
    public long contarOrdenesCerradas(LocalDate desde, LocalDate hasta, Long equipoId, TipoMantenimiento tipo) {
        if (desde == null) desde = hasta != null ? hasta.minusMonths(6).withDayOfMonth(1) : LocalDate.now().minusMonths(6).withDayOfMonth(1);
        if (hasta == null) hasta = LocalDate.now();
        if (hasta.isBefore(desde)) {
            LocalDate tmp = desde;
            desde = hasta;
            hasta = tmp;
        }
        return ordenRepository.findCerradasEnPeriodo(desde, hasta).stream()
                .filter(o -> equipoId == null || o.getEquipo().getId().equals(equipoId))
                .filter(o -> tipo == null || o.getTipo() == tipo)
                .count();
    }

    @Transactional(readOnly = true)
    public DashboardDTO construirDashboard(LocalDate desde, LocalDate hasta) {
        return construirDashboard(desde, hasta, null);
    }

    @Transactional(readOnly = true)
    public DashboardDTO construirDashboard(LocalDate desde, LocalDate hasta, TipoMantenimiento tipo) {
        if (desde == null) {
            desde = (hasta != null) ? YearMonth.from(hasta).atDay(1) : LocalDate.now().withDayOfMonth(1);
        }
        if (hasta == null) {
            hasta = YearMonth.from(desde).atEndOfMonth();
        }
        if (hasta.isBefore(desde)) {
            LocalDate tmp = desde;
            desde = hasta;
            hasta = tmp;
        }
        LocalDate fechaDesde = desde;
        LocalDate fechaHasta = hasta;

        DashboardDTO dashboard = new DashboardDTO();
        dashboard.setIndicadores(calcularIndicadores(fechaDesde, fechaHasta, null, tipo));

        Map<EstadoOrden, Long> conteo = new EnumMap<>(EstadoOrden.class);
        for (EstadoOrden estado : EstadoOrden.values()) {
            conteo.put(estado, 0L);
        }
        Specification<OrdenTrabajo> specConteo = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (tipo != null) {
                predicates.add(cb.equal(root.get("tipo"), tipo));
            }
            predicates.add(cb.greaterThanOrEqualTo(root.get("fechaProgramada"), fechaDesde));
            predicates.add(cb.lessThanOrEqualTo(root.get("fechaProgramada"), fechaHasta));
            return cb.and(predicates.toArray(Predicate[]::new));
        };
        for (OrdenTrabajo orden : ordenRepository.findAll(specConteo)) {
            conteo.merge(orden.getEstado(), 1L, Long::sum);
        }
        dashboard.setConteoPorEstado(conteo);

        List<IndicadorEquipoDTO> masFallas = dashboard.getIndicadores().stream()
                .filter(i -> i.getCantidadCorrectivas() > 0)
                .sorted((a, b) -> Long.compare(b.getCantidadCorrectivas(), a.getCantidadCorrectivas()))
                .limit(10)
                .toList();
        dashboard.setEquiposMasFallas(masFallas);

        Map<YearMonth, BigDecimal> costos = new LinkedHashMap<>();
        YearMonth mesFin = YearMonth.from(fechaHasta);
        YearMonth inicio = mesFin.minusMonths(5);
        for (int i = 0; i < 6; i++) {
            costos.put(inicio.plusMonths(i), BigDecimal.ZERO);
        }
        for (OrdenTrabajo o : ordenRepository.findCerradasEnPeriodo(inicio.atDay(1), mesFin.atEndOfMonth())) {
            if (tipo != null && o.getTipo() != tipo) continue;
            LocalDate fecha = o.getFechaCierre() != null ? o.getFechaCierre().toLocalDate() : o.getFechaProgramada();
            if (fecha == null) continue;
            YearMonth mes = YearMonth.from(fecha);
            if (costos.containsKey(mes) && o.getCostoTotal() != null) {
                costos.put(mes, costos.get(mes).add(o.getCostoTotal()));
            }
        }
        dashboard.setCostosPorMes(costos);

        List<OrdenTrabajo> vencidas = ordenRepository.findOrdenesVencidas(LocalDate.now()).stream()
                .filter(o -> tipo == null || o.getTipo() == tipo)
                .toList();
        dashboard.setOrdenesVencidas(vencidas);
        return dashboard;
    }
}
