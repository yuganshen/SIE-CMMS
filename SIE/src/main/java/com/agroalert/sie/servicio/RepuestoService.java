package com.agroalert.sie.servicio;

import com.agroalert.sie.dto.RepuestoForm;
import com.agroalert.sie.excepcion.RecursoNoEncontradoException;
import com.agroalert.sie.excepcion.ReglaNegocioException;
import com.agroalert.sie.modelo.Repuesto;
import com.agroalert.sie.repositorio.RepuestoRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
public class RepuestoService {

    private final RepuestoRepository repuestoRepository;

    public RepuestoService(RepuestoRepository repuestoRepository) {
        this.repuestoRepository = repuestoRepository;
    }

    @Transactional(readOnly = true)
    public List<Repuesto> listarActivos(String busqueda) {
        String textoFiltro = (busqueda != null && !busqueda.trim().isEmpty())
                ? busqueda.trim().toLowerCase(Locale.ROOT)
                : null;
        Specification<Repuesto> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.isTrue(root.get("activo")));
            if (textoFiltro != null) {
                String patron = "%" + textoFiltro + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("codigo")), patron),
                        cb.like(cb.lower(root.get("descripcion")), patron)
                ));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
        return repuestoRepository.findAll(spec);
    }

    @Transactional(readOnly = true)
    public Repuesto obtenerPorId(Long id) {
        return repuestoRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Repuesto no encontrado con ID: " + id));
    }

    @Transactional
    public Repuesto crear(RepuestoForm form) {
        if (form.getCodigo() == null || form.getCodigo().trim().isEmpty()) {
            throw new ReglaNegocioException("El código del repuesto es obligatorio.");
        }
        String codigo = form.getCodigo().trim().toUpperCase();
        if (repuestoRepository.existsByCodigo(codigo)) {
            throw new ReglaNegocioException("Ya existe un repuesto con el código '" + codigo + "'.");
        }
        if (form.getCostoUnitario() == null || form.getCostoUnitario().compareTo(BigDecimal.ZERO) <= 0) {
            throw new ReglaNegocioException("El costo unitario debe ser mayor a cero.");
        }
        if (form.getDescripcion() == null || form.getDescripcion().trim().isEmpty()) {
            throw new ReglaNegocioException("La descripción del repuesto es obligatoria.");
        }
        if (form.getUnidad() == null || form.getUnidad().trim().isEmpty()) {
            throw new ReglaNegocioException("La unidad de medida es obligatoria.");
        }

        Repuesto repuesto = new Repuesto();
        repuesto.setCodigo(codigo);
        repuesto.setDescripcion(form.getDescripcion().trim());
        repuesto.setUnidad(form.getUnidad().trim().toUpperCase());
        repuesto.setCostoUnitario(form.getCostoUnitario());
        repuesto.setActivo(true);

        return repuestoRepository.save(repuesto);
    }

    @Transactional
    public Repuesto actualizar(Long id, RepuestoForm form) {
        Repuesto repuesto = obtenerPorId(id);

        if (form.getCodigo() == null || form.getCodigo().trim().isEmpty()) {
            throw new ReglaNegocioException("El código del repuesto es obligatorio.");
        }
        String codigo = form.getCodigo().trim().toUpperCase();
        if (repuestoRepository.existsByCodigoAndIdNot(codigo, id)) {
            throw new ReglaNegocioException("Ya existe otro repuesto con el código '" + codigo + "'.");
        }
        if (form.getCostoUnitario() == null || form.getCostoUnitario().compareTo(BigDecimal.ZERO) <= 0) {
            throw new ReglaNegocioException("El costo unitario debe ser mayor a cero.");
        }
        if (form.getDescripcion() == null || form.getDescripcion().trim().isEmpty()) {
            throw new ReglaNegocioException("La descripción del repuesto es obligatoria.");
        }
        if (form.getUnidad() == null || form.getUnidad().trim().isEmpty()) {
            throw new ReglaNegocioException("La unidad de medida es obligatoria.");
        }

        repuesto.setCodigo(codigo);
        repuesto.setDescripcion(form.getDescripcion().trim());
        repuesto.setUnidad(form.getUnidad().trim().toUpperCase());
        repuesto.setCostoUnitario(form.getCostoUnitario());

        return repuestoRepository.save(repuesto);
    }

    @Transactional
    public void desactivar(Long id) {
        Repuesto repuesto = obtenerPorId(id);
        repuesto.setActivo(false);
        repuestoRepository.save(repuesto);
    }
}
