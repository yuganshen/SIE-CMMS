package com.agroalert.sie.repositorio;

import com.agroalert.sie.modelo.Repuesto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RepuestoRepository extends JpaRepository<Repuesto, Long> {

    Optional<Repuesto> findByCodigo(String codigo);

    boolean existsByCodigo(String codigo);

    boolean existsByCodigoAndIdNot(String codigo, Long id);

    List<Repuesto> findByActivoTrue();

    @Query("SELECT r FROM Repuesto r WHERE r.activo = true " +
           "AND (:filtro IS NULL OR :filtro = '' " +
           "     OR LOWER(r.codigo) LIKE LOWER(CONCAT('%', :filtro, '%')) " +
           "     OR LOWER(r.descripcion) LIKE LOWER(CONCAT('%', :filtro, '%')))")
    List<Repuesto> filtrarRepuestos(@Param("filtro") String filtro);
}
