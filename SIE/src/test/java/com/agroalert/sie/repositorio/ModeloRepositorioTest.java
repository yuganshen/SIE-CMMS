package com.agroalert.sie.repositorio;

import com.agroalert.sie.dto.FiltroOrdenForm;
import com.agroalert.sie.modelo.*;
import com.agroalert.sie.servicio.EquipoService;
import com.agroalert.sie.servicio.OrdenTrabajoService;
import com.agroalert.sie.servicio.RepuestoService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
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

    @Test
    @DisplayName("findByEquipoIdOrderByFechaProgramadaDesc inicializa tecnico y plan fuera de sesión")
    void findByEquipoIdOrderByFechaProgramadaDescInicializaRelaciones() {
        Usuario planner = new Usuario("planner2", "Planner Dos", "hash", Rol.PLANNER, true, LocalDateTime.now());
        entityManager.persist(planner);

        Usuario tecnico = new Usuario("tec2", "Técnico Asignado", "hash", Rol.TECNICO, true, LocalDateTime.now());
        entityManager.persist(tecnico);

        Equipo equipo = new Equipo("CAM-099", "Camión Prueba", TipoEquipo.CAMION, "Tajo",
                Criticidad.ALTA, EstadoEquipo.OPERATIVO, BigDecimal.valueOf(100), true, LocalDateTime.now());
        entityManager.persist(equipo);

        PlanPreventivo plan = new PlanPreventivo(equipo, "Plan 250h", TipoRegla.POR_HORAS, 250, Prioridad.MEDIA, null, BigDecimal.valueOf(250), true);
        entityManager.persist(plan);

        OrdenTrabajo otConTecnico = new OrdenTrabajo();
        otConTecnico.setCodigo("OT-2026-0100");
        otConTecnico.setEquipo(equipo);
        otConTecnico.setPlan(plan);
        otConTecnico.setReferenciaVencimiento("H-250");
        otConTecnico.setTipo(TipoMantenimiento.PREVENTIVO);
        otConTecnico.setPrioridad(Prioridad.MEDIA);
        otConTecnico.setDescripcion("Preventivo con técnico");
        otConTecnico.setEstado(EstadoOrden.EN_EJECUCION);
        otConTecnico.setFechaProgramada(LocalDate.of(2026, 6, 1));
        otConTecnico.setCreadoPor(planner);
        otConTecnico.setTecnico(tecnico);
        otConTecnico.setFechaCreacion(LocalDateTime.now());
        ordenTrabajoRepository.saveAndFlush(otConTecnico);

        OrdenTrabajo otSinTecnico = new OrdenTrabajo();
        otSinTecnico.setCodigo("OT-2026-0101");
        otSinTecnico.setEquipo(equipo);
        otSinTecnico.setTipo(TipoMantenimiento.CORRECTIVO);
        otSinTecnico.setPrioridad(Prioridad.ALTA);
        otSinTecnico.setDescripcion("Correctiva sin técnico");
        otSinTecnico.setEstado(EstadoOrden.CREADA);
        otSinTecnico.setFechaProgramada(LocalDate.of(2026, 6, 2));
        otSinTecnico.setCreadoPor(planner);
        otSinTecnico.setFechaCreacion(LocalDateTime.now());
        ordenTrabajoRepository.saveAndFlush(otSinTecnico);

        entityManager.clear();

        List<OrdenTrabajo> ordenes = ordenTrabajoRepository.findByEquipoIdOrderByFechaProgramadaDesc(equipo.getId());
        entityManager.clear();

        assertEquals(2, ordenes.size());
        assertEquals("OT-2026-0101", ordenes.get(0).getCodigo());
        assertNull(ordenes.get(0).getTecnico());
        assertNull(ordenes.get(0).getPlan());

        assertEquals("OT-2026-0100", ordenes.get(1).getCodigo());
        assertNotNull(ordenes.get(1).getTecnico());
        assertEquals("Técnico Asignado", ordenes.get(1).getTecnico().getNombreCompleto());
        assertNotNull(ordenes.get(1).getPlan());
        assertEquals("Plan 250h", ordenes.get(1).getPlan().getDescripcion());
    }

    @Test
    @DisplayName("Specification de OrdenTrabajo filtra dinámicamente con nulos y carga relaciones sin LazyInitializationException")
    void specificationOrdenTrabajoYEntityGraph() {
        Usuario planner = new Usuario("planner_spec", "Planner Spec", "hash", Rol.PLANNER, true, LocalDateTime.now());
        entityManager.persist(planner);

        Usuario tecnico = new Usuario("tec_spec", "Técnico Spec", "hash", Rol.TECNICO, true, LocalDateTime.now());
        entityManager.persist(tecnico);

        Equipo equipo = new Equipo("CAM-777", "Camión Spec", TipoEquipo.CAMION, "Tajo",
                Criticidad.ALTA, EstadoEquipo.OPERATIVO, BigDecimal.valueOf(50), true, LocalDateTime.now());
        entityManager.persist(equipo);

        PlanPreventivo plan = new PlanPreventivo(equipo, "Plan Spec", TipoRegla.POR_DIAS, 30, Prioridad.MEDIA, LocalDate.now(), null, true);
        entityManager.persist(plan);

        OrdenTrabajo ot1 = new OrdenTrabajo();
        ot1.setCodigo("OT-2026-0701");
        ot1.setEquipo(equipo);
        ot1.setPlan(plan);
        ot1.setReferenciaVencimiento("2026-07-01");
        ot1.setTipo(TipoMantenimiento.PREVENTIVO);
        ot1.setPrioridad(Prioridad.MEDIA);
        ot1.setDescripcion("Orden con plan y técnico");
        ot1.setEstado(EstadoOrden.APROBADA);
        ot1.setFechaProgramada(LocalDate.of(2026, 7, 1));
        ot1.setCreadoPor(planner);
        ot1.setTecnico(tecnico);
        ot1.setFechaCreacion(LocalDateTime.now());
        ordenTrabajoRepository.saveAndFlush(ot1);

        OrdenTrabajo ot2 = new OrdenTrabajo();
        ot2.setCodigo("OT-2026-0702");
        ot2.setEquipo(equipo);
        ot2.setTipo(TipoMantenimiento.CORRECTIVO);
        ot2.setPrioridad(Prioridad.ALTA);
        ot2.setDescripcion("Orden sin plan ni técnico");
        ot2.setEstado(EstadoOrden.CREADA);
        ot2.setFechaProgramada(LocalDate.of(2026, 7, 10));
        ot2.setCreadoPor(planner);
        ot2.setFechaCreacion(LocalDateTime.now());
        ordenTrabajoRepository.saveAndFlush(ot2);

        entityManager.clear();

        OrdenTrabajoService ordenService = new OrdenTrabajoService(
                ordenTrabajoRepository, equipoRepository, repuestoRepository,
                ordenRepuestoRepository, historialEstadoOrdenRepository, usuarioRepository,
                new BigDecimal("45.00")
        );

        // Sin filtros (todos nulos) debe devolver ambas órdenes ordenadas y con relaciones inicializadas
        List<OrdenTrabajo> todas = ordenService.listarOrdenes(new FiltroOrdenForm());
        entityManager.clear();
        assertEquals(2, todas.size());
        assertEquals("OT-2026-0702", todas.get(0).getCodigo());
        assertEquals("CAM-777", todas.get(0).getEquipo().getCodigo());
        assertEquals("Planner Spec", todas.get(0).getCreadoPor().getNombreCompleto());
        assertNull(todas.get(0).getTecnico());
        assertNull(todas.get(0).getPlan());

        assertEquals("OT-2026-0701", todas.get(1).getCodigo());
        assertEquals("Técnico Spec", todas.get(1).getTecnico().getNombreCompleto());
        assertEquals("Plan Spec", todas.get(1).getPlan().getDescripcion());

        // Con filtros parciales (estado + fechas)
        FiltroOrdenForm filtroParcial = new FiltroOrdenForm(
                EstadoOrden.APROBADA, null, null, equipo.getId(), tecnico.getId(),
                LocalDate.of(2026, 7, 1), LocalDate.of(2026, 7, 5)
        );
        List<OrdenTrabajo> filtradas = ordenService.listarOrdenes(filtroParcial);
        assertEquals(1, filtradas.size());
        assertEquals("OT-2026-0701", filtradas.get(0).getCodigo());
    }

    @Test
    @DisplayName("Specification de Equipo y Repuesto filtra correctamente con campos nulos o vacíos")
    void specificationEquipoYRepuesto() {
        Equipo eqActivo = new Equipo("CAM-801", "Camión Norte", TipoEquipo.CAMION, "Tajo Cerro Verde",
                Criticidad.ALTA, EstadoEquipo.OPERATIVO, BigDecimal.TEN, true, LocalDateTime.now());
        Equipo eqInactivo = new Equipo("CAM-802", "Camión Baja", TipoEquipo.CAMION, "Tajo Cerro Verde",
                Criticidad.BAJA, EstadoEquipo.FUERA_DE_SERVICIO, BigDecimal.TEN, false, LocalDateTime.now());
        entityManager.persist(eqActivo);
        entityManager.persist(eqInactivo);

        Repuesto rep1 = new Repuesto("REP-SPEC-1", "Filtro Primario", "UND", new BigDecimal("80.00"), true);
        Repuesto repInactivo = new Repuesto("REP-SPEC-2", "Filtro Inactivo", "UND", new BigDecimal("90.00"), false);
        entityManager.persist(rep1);
        entityManager.persist(repInactivo);
        entityManager.flush();
        entityManager.clear();

        EquipoService equipoService = new EquipoService(equipoRepository, ordenTrabajoRepository);
        assertEquals(1, equipoService.listarEquipos(null, "   ", null, null).size());
        assertEquals(1, equipoService.listarEquipos(TipoEquipo.CAMION, "cerro verde", Criticidad.ALTA, EstadoEquipo.OPERATIVO).size());
        assertEquals(0, equipoService.listarEquipos(TipoEquipo.PALA, null, null, null).size());

        RepuestoService repuestoService = new RepuestoService(repuestoRepository);
        assertEquals(1, repuestoService.listarActivos(null).size());
        assertEquals(1, repuestoService.listarActivos("   ").size());
        assertEquals(1, repuestoService.listarActivos("primario").size());
        assertEquals(0, repuestoService.listarActivos("inexistente").size());
    }
}
