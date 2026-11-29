package com.agroalert.sie.servicio;

import com.agroalert.sie.dto.PlanPreventivoForm;
import com.agroalert.sie.excepcion.RecursoNoEncontradoException;
import com.agroalert.sie.excepcion.ReglaNegocioException;
import com.agroalert.sie.modelo.*;
import com.agroalert.sie.repositorio.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class PlanPreventivoService {
    private final PlanPreventivoRepository planRepository;
    private final EquipoRepository equipoRepository;
    private final OrdenTrabajoRepository ordenRepository;
    private final UsuarioRepository usuarioRepository;
    private final HistorialEstadoOrdenRepository historialRepository;
    private final OrdenTrabajoService ordenTrabajoService;
    private final int diasAnticipacion;

    public PlanPreventivoService(PlanPreventivoRepository planRepository, EquipoRepository equipoRepository,
                                 OrdenTrabajoRepository ordenRepository, UsuarioRepository usuarioRepository,
                                 HistorialEstadoOrdenRepository historialRepository, OrdenTrabajoService ordenTrabajoService,
                                 @Value("${mantenimiento.alertas.dias-anticipacion:7}") int diasAnticipacion) {
        this.planRepository = planRepository; this.equipoRepository = equipoRepository;
        this.ordenRepository = ordenRepository; this.usuarioRepository = usuarioRepository;
        this.historialRepository = historialRepository; this.ordenTrabajoService = ordenTrabajoService;
        this.diasAnticipacion = diasAnticipacion;
    }

    @Transactional(readOnly = true)
    public List<PlanPreventivo> listarPlanes() { return planRepository.findAll(); }

    @Transactional(readOnly = true)
    public PlanPreventivo obtenerPorId(Long id) {
        return planRepository.findById(id).orElseThrow(() -> new RecursoNoEncontradoException("Plan preventivo no encontrado con ID: " + id));
    }

    @Transactional
    public PlanPreventivo crear(PlanPreventivoForm form) {
        validarForm(form);
        Equipo equipo = equipoRepository.findById(form.getEquipoId()).orElseThrow(() -> new RecursoNoEncontradoException("Equipo no encontrado con ID: " + form.getEquipoId()));
        if (!equipo.isActivo()) throw new ReglaNegocioException("El equipo debe estar activo.");
        PlanPreventivo plan = new PlanPreventivo(equipo, form.getDescripcion().trim(), form.getTipoRegla(), form.getFrecuencia(),
                form.getPrioridad(), form.getFechaProxima(), form.getHorasProximas(), true);
        return planRepository.save(plan);
    }

    @Transactional
    public PlanPreventivo editar(Long id, PlanPreventivoForm form) {
        validarForm(form);
        PlanPreventivo plan = obtenerPorId(id);
        Equipo equipo = equipoRepository.findById(form.getEquipoId()).orElseThrow(() -> new RecursoNoEncontradoException("Equipo no encontrado con ID: " + form.getEquipoId()));
        plan.setEquipo(equipo); plan.setDescripcion(form.getDescripcion().trim()); plan.setTipoRegla(form.getTipoRegla());
        plan.setFrecuencia(form.getFrecuencia()); plan.setPrioridad(form.getPrioridad());
        plan.setFechaProxima(form.getFechaProxima()); plan.setHorasProximas(form.getHorasProximas());
        return planRepository.save(plan);
    }

    @Transactional
    public void activar(Long id) { PlanPreventivo p = obtenerPorId(id); p.setActivo(true); planRepository.save(p); }

    @Transactional
    public void desactivar(Long id) { PlanPreventivo p = obtenerPorId(id); p.setActivo(false); planRepository.save(p); }

    private void validarForm(PlanPreventivoForm form) {
        if (form.getEquipoId() == null) throw new ReglaNegocioException("El equipo es obligatorio.");
        if (form.getDescripcion() == null || form.getDescripcion().trim().isEmpty()) throw new ReglaNegocioException("La descripción es obligatoria.");
        if (form.getTipoRegla() == null) throw new ReglaNegocioException("El tipo de regla es obligatorio.");
        if (form.getFrecuencia() == null || form.getFrecuencia() <= 0) throw new ReglaNegocioException("La frecuencia debe ser mayor que cero.");
        if (form.getPrioridad() == null) throw new ReglaNegocioException("La prioridad es obligatoria.");
        if (form.getTipoRegla() == TipoRegla.POR_DIAS && form.getFechaProxima() == null) throw new ReglaNegocioException("La fecha próxima es obligatoria para una regla por días.");
        if (form.getTipoRegla() == TipoRegla.POR_HORAS && (form.getHorasProximas() == null || form.getHorasProximas().compareTo(BigDecimal.ZERO) <= 0)) throw new ReglaNegocioException("Las horas próximas son obligatorias y deben ser mayores que cero para una regla por horas.");
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public int generarOrdenDesdePlan(Long planId) {
        PlanPreventivo plan = planRepository.findById(planId).orElse(null);
        if (plan == null || !plan.isActivo() || plan.getEquipo() == null || !plan.getEquipo().isActivo()) return 0;
        LocalDate hoy = LocalDate.now();
        String referencia = null;
        if (plan.getTipoRegla() == TipoRegla.POR_DIAS) {
            if (plan.getFechaProxima() == null || plan.getFechaProxima().isAfter(hoy)) return 0;
            referencia = plan.getFechaProxima().toString();
        } else {
            if (plan.getHorasProximas() == null || plan.getEquipo().getHorasUso() == null || plan.getEquipo().getHorasUso().compareTo(plan.getHorasProximas()) < 0) return 0;
            referencia = "H-" + plan.getHorasProximas().stripTrailingZeros().toPlainString();
        }
        if (ordenRepository.existsByPlanIdAndReferenciaVencimiento(planId, referencia)) return 0;
        Usuario sistema = usuarioRepository.findByUsername("sistema").orElseThrow(() -> new RecursoNoEncontradoException("Usuario sistema no encontrado."));
        try {
            OrdenTrabajo orden = new OrdenTrabajo();
            orden.setCodigo(ordenTrabajoService.generarSiguienteCodigo());
            orden.setEquipo(plan.getEquipo()); orden.setPlan(plan); orden.setReferenciaVencimiento(referencia);
            orden.setTipo(TipoMantenimiento.PREVENTIVO); orden.setPrioridad(plan.getPrioridad());
            orden.setDescripcion(plan.getDescripcion()); orden.setEstado(EstadoOrden.CREADA);
            orden.setFechaProgramada(hoy); orden.setCreadoPor(sistema); orden.setFechaCreacion(LocalDateTime.now());
            OrdenTrabajo guardada = ordenRepository.saveAndFlush(orden);
            historialRepository.save(new HistorialEstadoOrden(guardada, null, EstadoOrden.CREADA, sistema, LocalDateTime.now(), "Generación preventiva automática"));
            if (plan.getTipoRegla() == TipoRegla.POR_DIAS) plan.setFechaProxima(plan.getFechaProxima().plusDays(plan.getFrecuencia()));
            else plan.setHorasProximas(plan.getHorasProximas().add(BigDecimal.valueOf(plan.getFrecuencia())));
            planRepository.save(plan);
            return 1;
        } catch (DataIntegrityViolationException ex) {
            return 0;
        }
    }

    @Transactional(readOnly = true)
    public int revisarTodosLosPlanes() {
        int nuevas = 0;
        for (PlanPreventivo plan : planRepository.findByActivoTrue()) {
            try { nuevas += generarOrdenDesdePlan(plan.getId()); }
            catch (RuntimeException ignored) { }
        }
        return nuevas;
    }

    @Transactional(readOnly = true)
    public List<OrdenTrabajo> listarOrdenesVencidas() { return ordenRepository.findOrdenesVencidas(LocalDate.now()); }

    @Transactional(readOnly = true)
    public List<PlanPreventivo> listarPlanesProximosAVencer() {
        LocalDate hoy = LocalDate.now();
        LocalDate limite = hoy.plusDays(diasAnticipacion);
        return planRepository.findByActivoTrue().stream().filter(p -> {
            if (p.getTipoRegla() == TipoRegla.POR_DIAS) return p.getFechaProxima() != null && !p.getFechaProxima().isBefore(hoy) && !p.getFechaProxima().isAfter(limite);
            if (p.getTipoRegla() == TipoRegla.POR_HORAS && p.getHorasProximas() != null && p.getEquipo() != null) {
                BigDecimal faltante = p.getHorasProximas().subtract(p.getEquipo().getHorasUso() == null ? BigDecimal.ZERO : p.getEquipo().getHorasUso());
                return faltante.compareTo(BigDecimal.ZERO) >= 0 && faltante.compareTo(new BigDecimal("50")) <= 0;
            }
            return false;
        }).toList();
    }
}
