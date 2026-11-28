package com.agroalert.sie.repositorio;

import com.agroalert.sie.modelo.Criticidad;
import com.agroalert.sie.modelo.Equipo;
import com.agroalert.sie.modelo.EstadoEquipo;
import com.agroalert.sie.modelo.TipoEquipo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EquipoRepository extends JpaRepository<Equipo, Long> {

    Optional<Equipo> findByCodigo(String codigo);

    boolean existsByCodigo(String codigo);

    boolean existsByCodigoAndIdNot(String codigo, Long id);

    List<Equipo> findByActivoTrue();

    List<Equipo> findByTipoAndActivoTrue(TipoEquipo tipo);

    List<Equipo> findByEstadoAndActivoTrue(EstadoEquipo estado);

    List<Equipo> findByCriticidadAndActivoTrue(Criticidad criticidad);

    @Query("SELECT e FROM Equipo e WHERE e.activo = true " +
           "AND (:tipo IS NULL OR e.tipo = :tipo) " +
           "AND (:criticidad IS NULL OR e.criticidad = :criticidad) " +
           "AND (:estado IS NULL OR e.estado = :estado) " +
           "AND (:ubicacion IS NULL OR :ubicacion = '' OR LOWER(e.ubicacion) LIKE LOWER(CONCAT('%', :ubicacion, '%')))")
    List<Equipo> filtrarEquipos(
            @Param("tipo") TipoEquipo tipo,
            @Param("ubicacion") String ubicacion,
            @Param("criticidad") Criticidad criticidad,
            @Param("estado") EstadoEquipo estado
    );
}
