package com.agroalert.sie.servicio;

import com.agroalert.sie.dto.EquipoForm;
import com.agroalert.sie.excepcion.RecursoNoEncontradoException;
import com.agroalert.sie.excepcion.ReglaNegocioException;
import com.agroalert.sie.modelo.Criticidad;
import com.agroalert.sie.modelo.Equipo;
import com.agroalert.sie.modelo.EstadoEquipo;
import com.agroalert.sie.modelo.OrdenTrabajo;
import com.agroalert.sie.modelo.TipoEquipo;
import com.agroalert.sie.repositorio.EquipoRepository;
import com.agroalert.sie.repositorio.OrdenTrabajoRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
public class EquipoService {

    private final EquipoRepository equipoRepository;
    private final OrdenTrabajoRepository ordenTrabajoRepository;

    public EquipoService(EquipoRepository equipoRepository, OrdenTrabajoRepository ordenTrabajoRepository) {
        this.equipoRepository = equipoRepository;
        this.ordenTrabajoRepository = ordenTrabajoRepository;
    }

    @Transactional(readOnly = true)
    public List<Equipo> listarActivos() {
        return equipoRepository.findByActivoTrueOrderByCodigoAsc();
    }

    @Transactional(readOnly = true)
    public List<Equipo> listarEquipos(TipoEquipo tipo, String ubicacion, Criticidad criticidad, EstadoEquipo estado) {
        String ubicacionFiltro = (ubicacion != null && !ubicacion.trim().isEmpty())
                ? ubicacion.trim().toLowerCase(Locale.ROOT)
                : null;
        Specification<Equipo> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.isTrue(root.get("activo")));
            if (tipo != null) {
                predicates.add(cb.equal(root.get("tipo"), tipo));
            }
            if (criticidad != null) {
                predicates.add(cb.equal(root.get("criticidad"), criticidad));
            }
            if (estado != null) {
                predicates.add(cb.equal(root.get("estado"), estado));
            }
            if (ubicacionFiltro != null) {
                predicates.add(cb.like(cb.lower(root.get("ubicacion")), "%" + ubicacionFiltro + "%"));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
        return equipoRepository.findAll(spec);
    }

    @Transactional(readOnly = true)
    public Equipo obtenerPorId(Long id) {
        return equipoRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Equipo no encontrado con ID: " + id));
    }

    @Transactional(readOnly = true)
    public List<OrdenTrabajo> obtenerHistorialOrdenes(Long equipoId) {
        // Valida que el equipo exista
        obtenerPorId(equipoId);
        return ordenTrabajoRepository.findByEquipoIdOrderByFechaProgramadaDesc(equipoId);
    }

    @Transactional
    public Equipo crear(EquipoForm form) {
        if (form.getCodigo() == null || form.getCodigo().trim().isEmpty()) {
            throw new ReglaNegocioException("El código del equipo es obligatorio.");
        }
        String codigo = form.getCodigo().trim().toUpperCase();
        if (equipoRepository.existsByCodigo(codigo)) {
            throw new ReglaNegocioException("Ya existe un equipo con el código '" + codigo + "'.");
        }
        if (form.getHorasUso() == null || form.getHorasUso().compareTo(BigDecimal.ZERO) < 0) {
            throw new ReglaNegocioException("Las horas de uso deben ser mayores o iguales a cero.");
        }
        if (form.getTipo() == null) {
            throw new ReglaNegocioException("El tipo de equipo es obligatorio.");
        }
        if (form.getCriticidad() == null) {
            throw new ReglaNegocioException("La criticidad es obligatoria.");
        }
        if (form.getEstado() == null) {
            throw new ReglaNegocioException("El estado del equipo es obligatorio.");
        }

        Equipo equipo = new Equipo();
        equipo.setCodigo(codigo);
        equipo.setNombre(form.getNombre() != null ? form.getNombre().trim() : "");
        equipo.setTipo(form.getTipo());
        equipo.setUbicacion(form.getUbicacion() != null ? form.getUbicacion().trim() : "");
        equipo.setCriticidad(form.getCriticidad());
        equipo.setEstado(form.getEstado());
        equipo.setHorasUso(form.getHorasUso());
        equipo.setActivo(true);
        equipo.setFechaRegistro(LocalDateTime.now());

        return equipoRepository.save(equipo);
    }

    @Transactional
    public Equipo actualizar(Long id, EquipoForm form) {
        Equipo equipo = obtenerPorId(id);

        if (form.getCodigo() == null || form.getCodigo().trim().isEmpty()) {
            throw new ReglaNegocioException("El código del equipo es obligatorio.");
        }
        String codigo = form.getCodigo().trim().toUpperCase();
        if (equipoRepository.existsByCodigoAndIdNot(codigo, id)) {
            throw new ReglaNegocioException("Ya existe otro equipo con el código '" + codigo + "'.");
        }
        if (form.getHorasUso() == null || form.getHorasUso().compareTo(BigDecimal.ZERO) < 0) {
            throw new ReglaNegocioException("Las horas de uso deben ser mayores o iguales a cero.");
        }
        if (form.getTipo() == null) {
            throw new ReglaNegocioException("El tipo de equipo es obligatorio.");
        }
        if (form.getCriticidad() == null) {
            throw new ReglaNegocioException("La criticidad es obligatoria.");
        }
        if (form.getEstado() == null) {
            throw new ReglaNegocioException("El estado del equipo es obligatorio.");
        }

        equipo.setCodigo(codigo);
        equipo.setNombre(form.getNombre() != null ? form.getNombre().trim() : "");
        equipo.setTipo(form.getTipo());
        equipo.setUbicacion(form.getUbicacion() != null ? form.getUbicacion().trim() : "");
        equipo.setCriticidad(form.getCriticidad());
        equipo.setEstado(form.getEstado());
        equipo.setHorasUso(form.getHorasUso());

        return equipoRepository.save(equipo);
    }

    @Transactional
    public Equipo actualizarHorasUso(Long id, BigDecimal nuevasHoras) {
        Equipo equipo = obtenerPorId(id);

        if (nuevasHoras == null || nuevasHoras.compareTo(BigDecimal.ZERO) < 0) {
            throw new ReglaNegocioException("Las horas de uso deben ser mayores o iguales a cero.");
        }
        if (nuevasHoras.compareTo(equipo.getHorasUso()) < 0) {
            throw new ReglaNegocioException("Las nuevas horas de uso (" + nuevasHoras +
                    ") no pueden ser menores a las horas actuales (" + equipo.getHorasUso() + ").");
        }

        equipo.setHorasUso(nuevasHoras);
        return equipoRepository.save(equipo);
    }

    @Transactional
    public void desactivar(Long id) {
        Equipo equipo = obtenerPorId(id);
        equipo.setActivo(false);
        equipoRepository.save(equipo);
    }
}
