package com.agroalert.sie.repositorio;

import com.agroalert.sie.modelo.HistorialEstadoOrden;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface HistorialEstadoOrdenRepository extends JpaRepository<HistorialEstadoOrden, Long> {

    @EntityGraph(attributePaths = "usuario")
    List<HistorialEstadoOrden> findByOrdenIdOrderByFechaHoraAsc(Long ordenId);
}
