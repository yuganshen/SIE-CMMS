package com.agroalert.sie.repositorio;

import com.agroalert.sie.modelo.EstadoOrden;
import com.agroalert.sie.modelo.OrdenTrabajo;
import com.agroalert.sie.modelo.TipoMantenimiento;
import com.agroalert.sie.modelo.Usuario;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface OrdenTrabajoRepository extends JpaRepository<OrdenTrabajo, Long>, JpaSpecificationExecutor<OrdenTrabajo> {

    Optional<OrdenTrabajo> findByCodigo(String codigo);

    @Query("SELECT o FROM OrdenTrabajo o JOIN FETCH o.equipo LEFT JOIN FETCH o.plan LEFT JOIN FETCH o.creadoPor LEFT JOIN FETCH o.tecnico LEFT JOIN FETCH o.cerradoPor WHERE o.id = :id")
    Optional<OrdenTrabajo> findDetallePorId(@Param("id") Long id);

    boolean existsByCodigo(String codigo);

    boolean existsByPlanIdAndReferenciaVencimiento(Long planId, String referenciaVencimiento);

    List<OrdenTrabajo> findByTecnico(Usuario tecnico);

    List<OrdenTrabajo> findByTecnicoId(Long tecnicoId);

    @Query("SELECT o FROM OrdenTrabajo o JOIN FETCH o.equipo LEFT JOIN FETCH o.tecnico LEFT JOIN FETCH o.plan LEFT JOIN FETCH o.creadoPor WHERE o.tecnico.id = :tecnicoId ORDER BY o.fechaProgramada DESC, o.id DESC")
    List<OrdenTrabajo> findByTecnicoIdOrderByFechaProgramadaDesc(@Param("tecnicoId") Long tecnicoId);

    List<OrdenTrabajo> findByEquipoId(Long equipoId);

    @Query("SELECT o FROM OrdenTrabajo o JOIN FETCH o.equipo LEFT JOIN FETCH o.tecnico LEFT JOIN FETCH o.plan LEFT JOIN FETCH o.creadoPor WHERE o.equipo.id = :equipoId ORDER BY o.fechaProgramada DESC, o.id DESC")
    List<OrdenTrabajo> findByEquipoIdOrderByFechaProgramadaDesc(@Param("equipoId") Long equipoId);

    List<OrdenTrabajo> findByEstado(EstadoOrden estado);

    List<OrdenTrabajo> findByTipo(TipoMantenimiento tipo);

    @Query("SELECT o FROM OrdenTrabajo o JOIN FETCH o.equipo WHERE o.estado NOT IN (com.agroalert.sie.modelo.EstadoOrden.CERRADA, com.agroalert.sie.modelo.EstadoOrden.RECHAZADA) AND o.fechaProgramada < :hoy")
    List<OrdenTrabajo> findOrdenesVencidas(@Param("hoy") LocalDate hoy);

    @Query("SELECT o FROM OrdenTrabajo o JOIN FETCH o.equipo WHERE o.estado = com.agroalert.sie.modelo.EstadoOrden.CERRADA " +
           "AND ((o.fechaCierre IS NOT NULL AND CAST(o.fechaCierre AS LocalDate) BETWEEN :fechaDesde AND :fechaHasta) " +
           "OR (o.fechaCierre IS NULL AND o.fechaProgramada BETWEEN :fechaDesde AND :fechaHasta))")
    List<OrdenTrabajo> findCerradasEnPeriodo(@Param("fechaDesde") LocalDate fechaDesde,
                                              @Param("fechaHasta") LocalDate fechaHasta);

    @Query("SELECT o.codigo FROM OrdenTrabajo o WHERE o.codigo LIKE CONCAT('OT-', :anio, '-%') ORDER BY o.codigo DESC")
    List<String> findCodigosPorAnio(@Param("anio") String anio);

    @Override
    @EntityGraph(attributePaths = {"equipo", "plan", "creadoPor", "tecnico"})
    List<OrdenTrabajo> findAll(Specification<OrdenTrabajo> spec);

    @Override
    @EntityGraph(attributePaths = {"equipo", "plan", "creadoPor", "tecnico"})
    List<OrdenTrabajo> findAll(Specification<OrdenTrabajo> spec, Sort sort);
}
