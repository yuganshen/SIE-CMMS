package com.agroalert.sie.repositorio;

import com.agroalert.sie.modelo.*;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
class ModeloRepositorioTest {

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private EquipoRepository equipoRepository;

    @Autowired
    private RepuestoRepository repuestoRepository;

    @Autowired
    private PlanPreventivoRepository planPreventivoRepository;

    @Autowired
    private OrdenTrabajoRepository ordenTrabajoRepository;

    @Autowired
    private OrdenRepuestoRepository ordenRepuestoRepository;

    @Autowired
    private HistorialEstadoOrdenRepository historialEstadoOrdenRepository;

    @Test
    @DisplayName("Persistencia y consulta básica de Usuario, Equipo y PlanPreventivo")
    void persistenciaBasica() {
        Usuario usuario = new Usuario("supervisor1", "Supervisor Minero", "hash123", Rol.SUPERVISOR, true, LocalDateTime.now());
        entityManager.persist(usuario);
        entityManager.flush();

        Equipo equipo = new Equipo("CAM-001", "Camión Komatsu 930E", TipoEquipo.CAMION, "Mina Fase 2",
                Criticidad.ALTA, EstadoEquipo.OPERATIVO, BigDecimal.valueOf(1250.50), true, LocalDateTime.now());
        entityManager.persist(equipo);
        entityManager.flush();

        PlanPreventivo plan = new PlanPreventivo(equipo, "Mantenimiento 500 horas", TipoRegla.POR_HORAS,
                500, Prioridad.ALTA, null, BigDecimal.valueOf(1500), true);
        entityManager.persist(plan);
        entityManager.flush();

        Optional<Equipo> equipoConsultado = equipoRepository.findByCodigo("CAM-001");
        assertTrue(equipoConsultado.isPresent());
        assertEquals("Camión Komatsu 930E", equipoConsultado.get().getNombre());

        assertEquals(1, planPreventivoRepository.findByEquipoAndActivoTrue(equipo).size());
    }

    @Test
    @DisplayName("Flujo completo de persistencia de OrdenTrabajo con Repuesto e Historial")
    void persistenciaOrdenConRepuestoEHistorial() {
        Usuario planner = new Usuario("planner1", "Planner 1", "hash", Rol.PLANNER, true, LocalDateTime.now());
        entityManager.persist(planner);

        Usuario supervisor = new Usuario("supervisor1", "Supervisor 1", "hash", Rol.SUPERVISOR, true, LocalDateTime.now());
        entityManager.persist(supervisor);

        Equipo equipo = new Equipo("PAL-001", "Pala Eléctrica P&H", TipoEquipo.PALA, "Banco 12",
                Criticidad.ALTA, EstadoEquipo.OPERATIVO, BigDecimal.valueOf(3200), true, LocalDateTime.now());
        entityManager.persist(equipo);

        Repuesto repuesto = new Repuesto("REP-FIL-01", "Filtro Hidráulico de Alta Presión", "UND", BigDecimal.valueOf(350.00), true);
        entityManager.persist(repuesto);
        entityManager.flush();

        OrdenTrabajo orden = new OrdenTrabajo();
        orden.setCodigo("OT-2026-0001");
        orden.setEquipo(equipo);
        orden.setTipo(TipoMantenimiento.CORRECTIVO);
        orden.setPrioridad(Prioridad.ALTA);
        orden.setDescripcion("Cambio urgente de filtro por caída de presión");
        orden.setEstado(EstadoOrden.CREADA);
        orden.setFechaProgramada(LocalDate.now());
        orden.setCreadoPor(planner);
        orden.setFechaCreacion(LocalDateTime.now());
        orden = ordenTrabajoRepository.saveAndFlush(orden);

        // Registro de repuesto en la orden
        OrdenRepuesto ordenRepuesto = new OrdenRepuesto(
                orden,
                repuesto,
                BigDecimal.valueOf(2),
                repuesto.getCostoUnitario(),
                BigDecimal.valueOf(700.00)
        );
        ordenRepuestoRepository.saveAndFlush(ordenRepuesto);

        // Registro de historial
        HistorialEstadoOrden historial = new HistorialEstadoOrden(
                orden,
                null,
                EstadoOrden.CREADA,
                planner,
                LocalDateTime.now(),
                "Creación de orden correctiva"
        );
        historialEstadoOrdenRepository.saveAndFlush(historial);

        // Verificaciones
        Optional<OrdenTrabajo> otEncontrada = ordenTrabajoRepository.findByCodigo("OT-2026-0001");
        assertTrue(otEncontrada.isPresent());
        assertEquals(EstadoOrden.CREADA, otEncontrada.get().getEstado());

        assertEquals(1, ordenRepuestoRepository.findByOrdenId(orden.getId()).size());
        assertEquals(1, historialEstadoOrdenRepository.findByOrdenIdOrderByFechaHoraAsc(orden.getId()).size());
    }

    @Test
    @DisplayName("Restricción única para preventivos (plan_id, referencia_vencimiento) impide duplicados")
    void restriccionUnicaPlanReferenciaImpideDuplicados() {
        Usuario usuario = new Usuario("sistema", "Sistema", "hash", Rol.SUPERVISOR, false, LocalDateTime.now());
        entityManager.persist(usuario);

        Equipo equipo = new Equipo("BOM-001", "Bomba Centrífuga", TipoEquipo.BOMBA, "Planta",
                Criticidad.MEDIA, EstadoEquipo.OPERATIVO, BigDecimal.ZERO, true, LocalDateTime.now());
        entityManager.persist(equipo);

        PlanPreventivo plan = new PlanPreventivo(equipo, "Revisión mensual", TipoRegla.POR_DIAS, 30, Prioridad.MEDIA, LocalDate.now(), null, true);
        entityManager.persist(plan);
        entityManager.flush();

        OrdenTrabajo ot1 = new OrdenTrabajo();
        ot1.setCodigo("OT-2026-0010");
        ot1.setEquipo(equipo);
        ot1.setPlan(plan);
        ot1.setReferenciaVencimiento("2026-11-27");
        ot1.setTipo(TipoMantenimiento.PREVENTIVO);
        ot1.setPrioridad(Prioridad.MEDIA);
        ot1.setDescripcion("Preventivo 1");
        ot1.setEstado(EstadoOrden.CREADA);
        ot1.setFechaProgramada(LocalDate.now());
        ot1.setCreadoPor(usuario);
        ot1.setFechaCreacion(LocalDateTime.now());
        ordenTrabajoRepository.saveAndFlush(ot1);

        assertTrue(ordenTrabajoRepository.existsByPlanIdAndReferenciaVencimiento(plan.getId(), "2026-11-27"));

        // Intentar guardar una segunda OT con el mismo plan y referencia_vencimiento
        OrdenTrabajo ot2 = new OrdenTrabajo();
        ot2.setCodigo("OT-2026-0011");
        ot2.setEquipo(equipo);
        ot2.setPlan(plan);
        ot2.setReferenciaVencimiento("2026-11-27");
        ot2.setTipo(TipoMantenimiento.PREVENTIVO);
        ot2.setPrioridad(Prioridad.MEDIA);
        ot2.setDescripcion("Preventivo 2");
        ot2.setEstado(EstadoOrden.CREADA);
        ot2.setFechaProgramada(LocalDate.now());
        ot2.setCreadoPor(usuario);
        ot2.setFechaCreacion(LocalDateTime.now());

        assertThrows(DataIntegrityViolationException.class, () -> {
            ordenTrabajoRepository.saveAndFlush(ot2);
        });
    }
}
