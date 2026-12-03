package com.agroalert.sie.servicio;

import com.agroalert.sie.dto.AgregarRepuestoForm;
import com.agroalert.sie.dto.FiltroOrdenForm;
import com.agroalert.sie.dto.FinalizarOrdenForm;
import com.agroalert.sie.dto.OrdenTrabajoForm;
import com.agroalert.sie.excepcion.AccesoDenegadoException;
import com.agroalert.sie.excepcion.RecursoNoEncontradoException;
import com.agroalert.sie.excepcion.ReglaNegocioException;
import com.agroalert.sie.excepcion.TransicionInvalidaException;
import com.agroalert.sie.modelo.*;
import com.agroalert.sie.repositorio.*;
import jakarta.persistence.criteria.Predicate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class OrdenTrabajoService {

    private final OrdenTrabajoRepository ordenTrabajoRepository;
    private final EquipoRepository equipoRepository;
    private final RepuestoRepository repuestoRepository;
    private final OrdenRepuestoRepository ordenRepuestoRepository;
    private final HistorialEstadoOrdenRepository historialRepository;
    private final UsuarioRepository usuarioRepository;
    private final BigDecimal tarifaHoraConfig;

    public OrdenTrabajoService(
            OrdenTrabajoRepository ordenTrabajoRepository,
            EquipoRepository equipoRepository,
            RepuestoRepository repuestoRepository,
            OrdenRepuestoRepository ordenRepuestoRepository,
            HistorialEstadoOrdenRepository historialRepository,
            UsuarioRepository usuarioRepository,
            @Value("${mantenimiento.tarifa-hora}") BigDecimal tarifaHoraConfig) {
        this.ordenTrabajoRepository = ordenTrabajoRepository;
        this.equipoRepository = equipoRepository;
        this.repuestoRepository = repuestoRepository;
        this.ordenRepuestoRepository = ordenRepuestoRepository;
        this.historialRepository = historialRepository;
        this.usuarioRepository = usuarioRepository;
        this.tarifaHoraConfig = tarifaHoraConfig;
    }

    public synchronized String generarSiguienteCodigo() {
        int anio = LocalDate.now().getYear();
        String prefijoAnio = String.valueOf(anio);
        List<String> codigos = ordenTrabajoRepository.findCodigosPorAnio(prefijoAnio);
        int siguiente = 1;
        if (codigos != null && !codigos.isEmpty()) {
            for (String c : codigos) {
                try {
                    int lastDash = c.lastIndexOf('-');
                    if (lastDash >= 0 && lastDash + 1 < c.length()) {
                        int num = Integer.parseInt(c.substring(lastDash + 1));
                        if (num >= siguiente) {
                            siguiente = num + 1;
                        }
                    }
                } catch (NumberFormatException ignored) {
                }
            }
        }
        String codigo = String.format("OT-%d-%04d", anio, siguiente);
        while (ordenTrabajoRepository.existsByCodigo(codigo)) {
            siguiente++;
            codigo = String.format("OT-%d-%04d", anio, siguiente);
        }
        return codigo;
    }

    public void validarTransicion(EstadoOrden estadoActual, EstadoOrden estadoNuevo) {
        if (estadoNuevo == null) {
            throw new TransicionInvalidaException("El nuevo estado no puede ser nulo.");
        }
        if (estadoActual == null) {
            if (estadoNuevo != EstadoOrden.CREADA) {
                throw new TransicionInvalidaException("Una nueva orden de trabajo solo puede iniciar en estado CREADA.");
            }
            return;
        }
        if (estadoActual == estadoNuevo) {
            throw new TransicionInvalidaException("La orden ya se encuentra en estado " + estadoActual + ".");
        }
        boolean permitida = switch (estadoActual) {
            case CREADA -> (estadoNuevo == EstadoOrden.APROBADA || estadoNuevo == EstadoOrden.RECHAZADA);
            case APROBADA -> (estadoNuevo == EstadoOrden.EN_EJECUCION);
            case EN_EJECUCION -> (estadoNuevo == EstadoOrden.EJECUTADA);
            case EJECUTADA -> (estadoNuevo == EstadoOrden.CERRADA || estadoNuevo == EstadoOrden.EN_EJECUCION);
            case CERRADA, RECHAZADA -> false;
        };

        if (!permitida) {
            throw new TransicionInvalidaException("Transición de estado no permitida: de " + estadoActual + " a " + estadoNuevo + ".");
        }
    }

    @Transactional
    public OrdenTrabajo crearOrden(OrdenTrabajoForm form, Usuario usuario) {
        if (usuario == null) {
            throw new AccesoDenegadoException("Se requiere un usuario autenticado para crear una orden.");
        }
        boolean esPlanner = usuario.getRol() == Rol.PLANNER;
        boolean esSistema = "sistema".equalsIgnoreCase(usuario.getUsername());
        if (!esPlanner && !esSistema) {
            throw new AccesoDenegadoException("Solo el rol PLANNER o el usuario sistema pueden crear órdenes de trabajo.");
        }

        if (form.getEquipoId() == null) {
            throw new ReglaNegocioException("El equipo es obligatorio.");
        }
        Equipo equipo = equipoRepository.findById(form.getEquipoId())
                .orElseThrow(() -> new RecursoNoEncontradoException("Equipo no encontrado con ID: " + form.getEquipoId()));
        if (!equipo.isActivo()) {
            throw new ReglaNegocioException("El equipo '" + equipo.getCodigo() + "' se encuentra inactivo y no puede recibir órdenes de trabajo.");
        }

        if (form.getTipo() == null) {
            throw new ReglaNegocioException("El tipo de mantenimiento es obligatorio.");
        }
        if (form.getTipo() == TipoMantenimiento.CORRECTIVO && form.getFechaFalla() == null) {
            throw new ReglaNegocioException("La fecha y hora de la falla es obligatoria para órdenes de tipo CORRECTIVO.");
        }

        if (form.getPrioridad() == null) {
            throw new ReglaNegocioException("La prioridad es obligatoria.");
        }
        if (form.getDescripcion() == null || form.getDescripcion().trim().isEmpty()) {
            throw new ReglaNegocioException("La descripción es obligatoria.");
        }
        if (form.getFechaProgramada() == null) {
            throw new ReglaNegocioException("La fecha programada es obligatoria.");
        }

        OrdenTrabajo orden = new OrdenTrabajo();
        orden.setCodigo(generarSiguienteCodigo());
        orden.setEquipo(equipo);
        orden.setTipo(form.getTipo());
        orden.setPrioridad(form.getPrioridad());
        orden.setDescripcion(form.getDescripcion().trim());
        orden.setEstado(EstadoOrden.CREADA);
        orden.setFechaProgramada(form.getFechaProgramada());
        orden.setFechaFalla(form.getFechaFalla());
        orden.setCreadoPor(usuario);
        orden.setFechaCreacion(LocalDateTime.now());

        OrdenTrabajo guardada = ordenTrabajoRepository.save(orden);

        HistorialEstadoOrden historial = new HistorialEstadoOrden(
                guardada,
                null,
                EstadoOrden.CREADA,
                usuario,
                LocalDateTime.now(),
                "Creación de la orden de trabajo"
        );
        historialRepository.save(historial);

        return guardada;
    }

    @Transactional
    public OrdenTrabajo aprobar(Long ordenId, Usuario usuario) {
        if (usuario == null || usuario.getRol() != Rol.SUPERVISOR) {
            throw new AccesoDenegadoException("Solo un supervisor puede aprobar órdenes de trabajo.");
        }
        OrdenTrabajo orden = buscarOrdenPorId(ordenId);
        validarTransicion(orden.getEstado(), EstadoOrden.APROBADA);

        EstadoOrden estadoAnterior = orden.getEstado();
        orden.setEstado(EstadoOrden.APROBADA);
        OrdenTrabajo actualizada = ordenTrabajoRepository.save(orden);

        HistorialEstadoOrden historial = new HistorialEstadoOrden(
                actualizada,
                estadoAnterior,
                EstadoOrden.APROBADA,
                usuario,
                LocalDateTime.now(),
                "Orden aprobada por supervisor"
        );
        historialRepository.save(historial);

        return actualizada;
    }

    @Transactional
    public OrdenTrabajo rechazar(Long ordenId, String motivoRechazo, Usuario usuario) {
        if (usuario == null || usuario.getRol() != Rol.SUPERVISOR) {
            throw new AccesoDenegadoException("Solo un supervisor puede rechazar órdenes de trabajo.");
        }
        if (motivoRechazo == null || motivoRechazo.trim().isEmpty()) {
            throw new ReglaNegocioException("El motivo de rechazo es obligatorio.");
        }
        OrdenTrabajo orden = buscarOrdenPorId(ordenId);
        validarTransicion(orden.getEstado(), EstadoOrden.RECHAZADA);

        EstadoOrden estadoAnterior = orden.getEstado();
        orden.setEstado(EstadoOrden.RECHAZADA);
        orden.setMotivoRechazo(motivoRechazo.trim());
        OrdenTrabajo actualizada = ordenTrabajoRepository.save(orden);

        HistorialEstadoOrden historial = new HistorialEstadoOrden(
                actualizada,
                estadoAnterior,
                EstadoOrden.RECHAZADA,
                usuario,
                LocalDateTime.now(),
                motivoRechazo.trim()
        );
        historialRepository.save(historial);

        return actualizada;
    }

    @Transactional
    public OrdenTrabajo asignarTecnico(Long ordenId, Long tecnicoId, Usuario usuario) {
        if (usuario == null || usuario.getRol() != Rol.PLANNER) {
            throw new AccesoDenegadoException("Solo el rol PLANNER puede asignar técnicos a órdenes de trabajo.");
        }
        OrdenTrabajo orden = buscarOrdenPorId(ordenId);
        if (orden.getEstado() != EstadoOrden.APROBADA) {
            throw new ReglaNegocioException("Solo se puede asignar técnico a órdenes en estado APROBADA.");
        }
        if (tecnicoId == null) {
            throw new ReglaNegocioException("Debe seleccionar un técnico.");
        }
        Usuario tecnico = usuarioRepository.findById(tecnicoId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Técnico no encontrado con ID: " + tecnicoId));
        if (!tecnico.isActivo()) {
            throw new ReglaNegocioException("El técnico asignado debe estar activo.");
        }
        if (tecnico.getRol() != Rol.TECNICO) {
            throw new ReglaNegocioException("El usuario seleccionado no tiene el rol de TECNICO.");
        }

        orden.setTecnico(tecnico);
        OrdenTrabajo actualizada = ordenTrabajoRepository.save(orden);

        HistorialEstadoOrden historial = new HistorialEstadoOrden(
                actualizada,
                EstadoOrden.APROBADA,
                EstadoOrden.APROBADA,
                usuario,
                LocalDateTime.now(),
                "Técnico asignado: " + tecnico.getNombreCompleto()
        );
        historialRepository.save(historial);

        return actualizada;
    }

    @Transactional
    public OrdenTrabajo iniciarEjecucion(Long ordenId, Usuario usuario) {
        OrdenTrabajo orden = buscarOrdenPorId(ordenId);
        validarTecnicoAsignado(orden, usuario, "iniciar su ejecución");
        validarTransicion(orden.getEstado(), EstadoOrden.EN_EJECUCION);

        EstadoOrden estadoAnterior = orden.getEstado();
        orden.setEstado(EstadoOrden.EN_EJECUCION);
        orden.setFechaInicio(LocalDateTime.now());
        orden.setTarifaHora(this.tarifaHoraConfig);

        if (orden.getTipo() == TipoMantenimiento.CORRECTIVO) {
            orden.getEquipo().setEstado(EstadoEquipo.EN_MANTENIMIENTO);
            equipoRepository.save(orden.getEquipo());
        }

        OrdenTrabajo actualizada = ordenTrabajoRepository.save(orden);

        HistorialEstadoOrden historial = new HistorialEstadoOrden(
                actualizada,
                estadoAnterior,
                EstadoOrden.EN_EJECUCION,
                usuario,
                LocalDateTime.now(),
                "Inicio de ejecución por técnico asignado"
        );
        historialRepository.save(historial);

        return actualizada;
    }

    @Transactional
    public OrdenRepuesto agregarRepuesto(Long ordenId, AgregarRepuestoForm form, Usuario usuario) {
        if (form.getRepuestoId() == null) {
            throw new ReglaNegocioException("El repuesto es obligatorio.");
        }
        return agregarRepuesto(ordenId, form.getRepuestoId(), form.getCantidad(), usuario);
    }

    @Transactional
    public OrdenRepuesto agregarRepuesto(Long ordenId, Long repuestoId, BigDecimal cantidad, Usuario usuario) {
        OrdenTrabajo orden = buscarOrdenPorId(ordenId);
        validarTecnicoAsignado(orden, usuario, "gestionar repuestos en esta orden");

        if (orden.getEstado() != EstadoOrden.EN_EJECUCION) {
            throw new ReglaNegocioException("Solo se pueden agregar repuestos cuando la orden está EN_EJECUCION.");
        }
        if (cantidad == null || cantidad.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ReglaNegocioException("La cantidad de repuestos debe ser mayor a cero.");
        }

        Repuesto repuesto = repuestoRepository.findById(repuestoId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Repuesto no encontrado con ID: " + repuestoId));
        if (!repuesto.isActivo()) {
            throw new ReglaNegocioException("El repuesto '" + repuesto.getDescripcion() + "' se encuentra inactivo.");
        }

        Optional<OrdenRepuesto> existente = ordenRepuestoRepository.findByOrdenIdAndRepuestoId(orden.getId(), repuesto.getId());
        if (existente.isPresent()) {
            OrdenRepuesto linea = existente.get();
            BigDecimal nuevaCantidad = linea.getCantidad().add(cantidad);
            linea.setCantidad(nuevaCantidad);
            linea.setSubtotal(nuevaCantidad.multiply(linea.getCostoUnitario()).setScale(2, java.math.RoundingMode.HALF_UP));
            return ordenRepuestoRepository.save(linea);
        } else {
            BigDecimal costoUnitario = repuesto.getCostoUnitario();
            BigDecimal subtotal = cantidad.multiply(costoUnitario).setScale(2, java.math.RoundingMode.HALF_UP);
            OrdenRepuesto nuevaLinea = new OrdenRepuesto(orden, repuesto, cantidad, costoUnitario, subtotal);
            return ordenRepuestoRepository.save(nuevaLinea);
        }
    }

    @Transactional
    public void quitarRepuesto(Long ordenId, Long repuestoId, Usuario usuario) {
        OrdenTrabajo orden = buscarOrdenPorId(ordenId);
        validarTecnicoAsignado(orden, usuario, "quitar repuestos de esta orden");

        if (orden.getEstado() != EstadoOrden.EN_EJECUCION) {
            throw new ReglaNegocioException("Solo se pueden quitar repuestos cuando la orden está EN_EJECUCION.");
        }

        OrdenRepuesto linea = ordenRepuestoRepository.findByOrdenIdAndRepuestoId(ordenId, repuestoId)
                .orElseThrow(() -> new RecursoNoEncontradoException("El repuesto no está registrado en esta orden de trabajo."));
        ordenRepuestoRepository.delete(linea);
    }

    @Transactional
    public OrdenTrabajo finalizarEjecucion(Long ordenId, FinalizarOrdenForm form, Usuario usuario) {
        OrdenTrabajo orden = buscarOrdenPorId(ordenId);
        validarTecnicoAsignado(orden, usuario, "finalizar su ejecución");
        validarTransicion(orden.getEstado(), EstadoOrden.EJECUTADA);

        if (form.getHorasTrabajadas() == null || form.getHorasTrabajadas().compareTo(BigDecimal.ZERO) <= 0) {
            throw new ReglaNegocioException("Las horas trabajadas deben ser mayores a cero.");
        }
        if (form.getHorasParada() == null || form.getHorasParada().compareTo(BigDecimal.ZERO) < 0) {
            throw new ReglaNegocioException("Las horas de parada no pueden ser negativas.");
        }

        EstadoOrden estadoAnterior = orden.getEstado();
        orden.setEstado(EstadoOrden.EJECUTADA);
        orden.setFechaFin(LocalDateTime.now());
        orden.setHorasTrabajadas(form.getHorasTrabajadas());
        orden.setHorasParada(form.getHorasParada());
        orden.setObservaciones(form.getObservaciones() != null ? form.getObservaciones().trim() : null);

        OrdenTrabajo actualizada = ordenTrabajoRepository.save(orden);

        HistorialEstadoOrden historial = new HistorialEstadoOrden(
                actualizada,
                estadoAnterior,
                EstadoOrden.EJECUTADA,
                usuario,
                LocalDateTime.now(),
                form.getObservaciones() != null && !form.getObservaciones().trim().isEmpty()
                        ? form.getObservaciones().trim()
                        : "Finalización de trabajos por técnico"
        );
        historialRepository.save(historial);

        return actualizada;
    }

    @Transactional
    public OrdenTrabajo devolverAEjecucion(Long ordenId, String comentario, Usuario usuario) {
        if (usuario == null || usuario.getRol() != Rol.SUPERVISOR) {
            throw new AccesoDenegadoException("Solo un supervisor puede devolver la orden a ejecución.");
        }
        if (comentario == null || comentario.trim().isEmpty()) {
            throw new ReglaNegocioException("El comentario es obligatorio al devolver la orden a ejecución.");
        }
        OrdenTrabajo orden = buscarOrdenPorId(ordenId);
        validarTransicion(orden.getEstado(), EstadoOrden.EN_EJECUCION);

        EstadoOrden estadoAnterior = orden.getEstado();
        orden.setEstado(EstadoOrden.EN_EJECUCION);
        OrdenTrabajo actualizada = ordenTrabajoRepository.save(orden);

        HistorialEstadoOrden historial = new HistorialEstadoOrden(
                actualizada,
                estadoAnterior,
                EstadoOrden.EN_EJECUCION,
                usuario,
                LocalDateTime.now(),
                comentario.trim()
        );
        historialRepository.save(historial);

        return actualizada;
    }

    @Transactional
    public OrdenTrabajo cerrarOrden(Long ordenId, Usuario usuario) {
        if (usuario == null || usuario.getRol() != Rol.SUPERVISOR) {
            throw new AccesoDenegadoException("Solo un supervisor puede cerrar la orden de trabajo.");
        }
        OrdenTrabajo orden = buscarOrdenPorId(ordenId);
        validarTransicion(orden.getEstado(), EstadoOrden.CERRADA);

        List<OrdenRepuesto> repuestosUsados = ordenRepuestoRepository.findByOrdenId(orden.getId());
        BigDecimal costoRepuestos = repuestosUsados.stream()
                .map(OrdenRepuesto::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, java.math.RoundingMode.HALF_UP);

        BigDecimal tarifa = orden.getTarifaHora() != null ? orden.getTarifaHora() : this.tarifaHoraConfig;
        orden.setTarifaHora(tarifa);

        BigDecimal horas = orden.getHorasTrabajadas() != null ? orden.getHorasTrabajadas() : BigDecimal.ZERO;
        BigDecimal costoManoObra = horas.multiply(tarifa).setScale(2, java.math.RoundingMode.HALF_UP);
        BigDecimal costoTotal = costoRepuestos.add(costoManoObra).setScale(2, java.math.RoundingMode.HALF_UP);

        EstadoOrden estadoAnterior = orden.getEstado();
        orden.setCostoRepuestos(costoRepuestos);
        orden.setCostoManoObra(costoManoObra);
        orden.setCostoTotal(costoTotal);
        orden.setEstado(EstadoOrden.CERRADA);
        orden.setCerradoPor(usuario);
        orden.setFechaCierre(LocalDateTime.now());

        if (orden.getEquipo().getEstado() == EstadoEquipo.EN_MANTENIMIENTO) {
            orden.getEquipo().setEstado(EstadoEquipo.OPERATIVO);
            equipoRepository.save(orden.getEquipo());
        }

        OrdenTrabajo actualizada = ordenTrabajoRepository.save(orden);

        HistorialEstadoOrden historial = new HistorialEstadoOrden(
                actualizada,
                estadoAnterior,
                EstadoOrden.CERRADA,
                usuario,
                LocalDateTime.now(),
                "Orden cerrada y liquidada"
        );
        historialRepository.save(historial);

        return actualizada;
    }

    public boolean esVencida(OrdenTrabajo orden) {
        return orden != null && orden.isVencida();
    }

    @Transactional(readOnly = true)
    public List<OrdenTrabajo> listarOrdenes(FiltroOrdenForm filtro) {
        Specification<OrdenTrabajo> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (filtro != null) {
                if (filtro.getEstado() != null) {
                    predicates.add(cb.equal(root.get("estado"), filtro.getEstado()));
                }
                if (filtro.getTipo() != null) {
                    predicates.add(cb.equal(root.get("tipo"), filtro.getTipo()));
                }
                if (filtro.getPrioridad() != null) {
                    predicates.add(cb.equal(root.get("prioridad"), filtro.getPrioridad()));
                }
                if (filtro.getEquipoId() != null) {
                    predicates.add(cb.equal(root.get("equipo").get("id"), filtro.getEquipoId()));
                }
                if (filtro.getTecnicoId() != null) {
                    predicates.add(cb.equal(root.get("tecnico").get("id"), filtro.getTecnicoId()));
                }
                if (filtro.getFechaDesde() != null) {
                    predicates.add(cb.greaterThanOrEqualTo(root.get("fechaProgramada"), filtro.getFechaDesde()));
                }
                if (filtro.getFechaHasta() != null) {
                    predicates.add(cb.lessThanOrEqualTo(root.get("fechaProgramada"), filtro.getFechaHasta()));
                }
            }
            return predicates.isEmpty() ? null : cb.and(predicates.toArray(Predicate[]::new));
        };
        Sort sort = Sort.by(Sort.Order.desc("fechaProgramada"), Sort.Order.desc("id"));
        return ordenTrabajoRepository.findAll(spec, sort);
    }

    @Transactional(readOnly = true)
    public List<OrdenTrabajo> listarMisOrdenes(Long tecnicoId, Usuario usuario) {
        if (usuario != null && usuario.getRol() == Rol.TECNICO && !usuario.getId().equals(tecnicoId)) {
            throw new AccesoDenegadoException("No tiene permisos para consultar órdenes de otro técnico.");
        }
        return ordenTrabajoRepository.findByTecnicoIdOrderByFechaProgramadaDesc(tecnicoId);
    }

    @Transactional(readOnly = true)
    public OrdenTrabajo obtenerPorId(Long id, Usuario usuario) {
        OrdenTrabajo orden = ordenTrabajoRepository.findDetallePorId(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Orden de trabajo no encontrada con ID: " + id));
        if (usuario != null && usuario.getRol() == Rol.TECNICO) {
            if (orden.getTecnico() == null || !orden.getTecnico().getId().equals(usuario.getId())) {
                throw new AccesoDenegadoException("No tiene permisos para acceder a esta orden de trabajo.");
            }
        }
        return orden;
    }

    @Transactional(readOnly = true)
    public List<OrdenRepuesto> obtenerRepuestosDeOrden(Long ordenId) {
        return ordenRepuestoRepository.findByOrdenId(ordenId);
    }

    @Transactional(readOnly = true)
    public List<HistorialEstadoOrden> obtenerHistorial(Long ordenId) {
        return historialRepository.findByOrdenIdOrderByFechaHoraAsc(ordenId);
    }

    private OrdenTrabajo buscarOrdenPorId(Long id) {
        return ordenTrabajoRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Orden de trabajo no encontrada con ID: " + id));
    }

    private void validarTecnicoAsignado(OrdenTrabajo orden, Usuario usuario, String accion) {
        if (usuario == null) {
            throw new AccesoDenegadoException("Se requiere un usuario autenticado para " + accion + ".");
        }
        if (usuario.getRol() != Rol.TECNICO) {
            throw new AccesoDenegadoException("Solo un técnico puede " + accion + ".");
        }
        if (orden.getTecnico() == null || !orden.getTecnico().getId().equals(usuario.getId())) {
            throw new AccesoDenegadoException("Solo el técnico asignado a esta orden puede " + accion + ".");
        }
    }
}
