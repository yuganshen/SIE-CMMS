package com.agroalert.sie.repositorio;

import com.agroalert.sie.modelo.Equipo;
import com.agroalert.sie.modelo.PlanPreventivo;
import com.agroalert.sie.modelo.TipoRegla;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PlanPreventivoRepository extends JpaRepository<PlanPreventivo, Long> {

    @EntityGraph(attributePaths = "equipo")
    List<PlanPreventivo> findByActivoTrue();

    @EntityGraph(attributePaths = "equipo")
    @Override
    List<PlanPreventivo> findAll();

    List<PlanPreventivo> findByEquipoAndActivoTrue(Equipo equipo);

    List<PlanPreventivo> findByEquipoIdAndActivoTrue(Long equipoId);

    List<PlanPreventivo> findByTipoReglaAndActivoTrue(TipoRegla tipoRegla);
}
