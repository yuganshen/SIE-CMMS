package com.agroalert.sie.repositorio;

import com.agroalert.sie.modelo.OrdenRepuesto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface OrdenRepuestoRepository extends JpaRepository<OrdenRepuesto, Long> {

    List<OrdenRepuesto> findByOrdenId(Long ordenId);

    Optional<OrdenRepuesto> findByOrdenIdAndRepuestoId(Long ordenId, Long repuestoId);

    void deleteByOrdenIdAndRepuestoId(Long ordenId, Long repuestoId);
}
