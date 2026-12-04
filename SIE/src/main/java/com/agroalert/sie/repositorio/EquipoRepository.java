package com.agroalert.sie.repositorio;

import com.agroalert.sie.modelo.Criticidad;
import com.agroalert.sie.modelo.Equipo;
import com.agroalert.sie.modelo.EstadoEquipo;
import com.agroalert.sie.modelo.TipoEquipo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EquipoRepository extends JpaRepository<Equipo, Long>, JpaSpecificationExecutor<Equipo> {

    Optional<Equipo> findByCodigo(String codigo);

    boolean existsByCodigo(String codigo);

    boolean existsByCodigoAndIdNot(String codigo, Long id);

    List<Equipo> findByActivoTrue();

    List<Equipo> findByActivoTrueOrderByCodigoAsc();

    List<Equipo> findByTipoAndActivoTrue(TipoEquipo tipo);

    List<Equipo> findByEstadoAndActivoTrue(EstadoEquipo estado);

    List<Equipo> findByCriticidadAndActivoTrue(Criticidad criticidad);
}
