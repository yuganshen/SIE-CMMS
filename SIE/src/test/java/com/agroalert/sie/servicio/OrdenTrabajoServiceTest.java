package com.agroalert.sie.servicio;

import com.agroalert.sie.dto.AgregarRepuestoForm;
import com.agroalert.sie.dto.FiltroOrdenForm;
import com.agroalert.sie.dto.FinalizarOrdenForm;
import com.agroalert.sie.dto.OrdenTrabajoForm;
import com.agroalert.sie.excepcion.AccesoDenegadoException;
import com.agroalert.sie.excepcion.RecursoNoEncontradoException;
import com.agroalert.sie.excepcion.ReglaNegocioException;
import com.agroalert.sie.excepcion.TransicionInvalidaException;
import com.agroalert.sie.modelo.*;
import com.agroalert.sie.repositorio.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrdenTrabajoServiceTest {

    @Mock
    private OrdenTrabajoRepository ordenTrabajoRepository;

    @Mock
    private EquipoRepository equipoRepository;

    @Mock
    private RepuestoRepository repuestoRepository;

    @Mock
    private OrdenRepuestoRepository ordenRepuestoRepository;

    @Mock
    private HistorialEstadoOrdenRepository historialRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    private final BigDecimal tarifaHoraConfig = new BigDecimal("45.00");

    private OrdenTrabajoService ordenTrabajoService;

    private Usuario usuarioPlanner;
    private Usuario usuarioSupervisor;
    private Usuario usuarioTecnico1;
    private Usuario usuarioTecnico2;
    private Equipo equipoActivo;

    @BeforeEach
    void setUp() {
        ordenTrabajoService = new OrdenTrabajoService(
                ordenTrabajoRepository,
                equipoRepository,
                repuestoRepository,
                ordenRepuestoRepository,
                historialRepository,
                usuarioRepository,
                tarifaHoraConfig
        );

        usuarioPlanner = new Usuario("planner", "Planner User", "hash", Rol.PLANNER, true, LocalDateTime.now());
        usuarioPlanner.setId(1L);

        usuarioSupervisor = new Usuario("supervisor", "Supervisor User", "hash", Rol.SUPERVISOR, true, LocalDateTime.now());
        usuarioSupervisor.setId(2L);

        usuarioTecnico1 = new Usuario("tecnico1", "Técnico Juan", "hash", Rol.TECNICO, true, LocalDateTime.now());
        usuarioTecnico1.setId(3L);

        usuarioTecnico2 = new Usuario("tecnico2", "Técnico Pedro", "hash", Rol.TECNICO, true, LocalDateTime.now());
        usuarioTecnico2.setId(4L);

        equipoActivo = new Equipo("CAM-001", "Camión CAT", TipoEquipo.CAMION, "Tajo", Criticidad.ALTA, EstadoEquipo.OPERATIVO, BigDecimal.ZERO, true, LocalDateTime.now());
        equipoActivo.setId(10L);
    }

    // ---------------------------------------------------------
    // 1. MÁQUINA DE ESTADOS (validarTransicion)
    // ---------------------------------------------------------
    @Test
    @DisplayName("Transiciones válidas según sección 5 de AGENTS.md no lanzan excepción")
    void transicionesValidasNoLanzanExcepcion() {
        assertDoesNotThrow(() -> ordenTrabajoService.validarTransicion(null, EstadoOrden.CREADA));
        assertDoesNotThrow(() -> ordenTrabajoService.validarTransicion(EstadoOrden.CREADA, EstadoOrden.APROBADA));
        assertDoesNotThrow(() -> ordenTrabajoService.validarTransicion(EstadoOrden.CREADA, EstadoOrden.RECHAZADA));
        assertDoesNotThrow(() -> ordenTrabajoService.validarTransicion(EstadoOrden.APROBADA, EstadoOrden.EN_EJECUCION));
        assertDoesNotThrow(() -> ordenTrabajoService.validarTransicion(EstadoOrden.EN_EJECUCION, EstadoOrden.EJECUTADA));
        assertDoesNotThrow(() -> ordenTrabajoService.validarTransicion(EstadoOrden.EJECUTADA, EstadoOrden.CERRADA));
        assertDoesNotThrow(() -> ordenTrabajoService.validarTransicion(EstadoOrden.EJECUTADA, EstadoOrden.EN_EJECUCION));
    }

    @Test
    @DisplayName("Transición inválida (ej. CREADA -> CERRADA) lanza TransicionInvalidaException")
    void transicionInvalidaCreadaACerradaLanzaExcepcion() {
        TransicionInvalidaException ex = assertThrows(TransicionInvalidaException.class, () ->
                ordenTrabajoService.validarTransicion(EstadoOrden.CREADA, EstadoOrden.CERRADA));
        assertTrue(ex.getMessage().contains("Transición de estado no permitida"));
    }

    @Test
    @DisplayName("Transiciones desde CERRADA o RECHAZADA están prohibidas y lanzan TransicionInvalidaException")
    void transicionesDesdeTerminalesLanzanExcepcion() {
        assertThrows(TransicionInvalidaException.class, () ->
                ordenTrabajoService.validarTransicion(EstadoOrden.CERRADA, EstadoOrden.EN_EJECUCION));
        assertThrows(TransicionInvalidaException.class, () ->
                ordenTrabajoService.validarTransicion(EstadoOrden.RECHAZADA, EstadoOrden.APROBADA));
    }

    // ---------------------------------------------------------
    // 2. CREACIÓN DE ORDEN
    // ---------------------------------------------------------
    @Test
    @DisplayName("Crear orden como PLANNER con equipo activo genera código, estado CREADA e historial inicial")
    void crearOrdenPlannerExitoso() {
        OrdenTrabajoForm form = new OrdenTrabajoForm(
                10L,
                TipoMantenimiento.CORRECTIVO,
                Prioridad.ALTA,
                "Falla en caja de cambios",
                LocalDate.now().plusDays(1),
                LocalDateTime.now().minusHours(2)
        );

        when(equipoRepository.findById(10L)).thenReturn(Optional.of(equipoActivo));
        when(ordenTrabajoRepository.findCodigosPorAnio(anyString())).thenReturn(List.of("OT-2026-0005"));
        when(ordenTrabajoRepository.existsByCodigo("OT-2026-0006")).thenReturn(false);
        when(ordenTrabajoRepository.save(any(OrdenTrabajo.class))).thenAnswer(inv -> inv.getArgument(0));

        OrdenTrabajo creada = ordenTrabajoService.crearOrden(form, usuarioPlanner);

        assertNotNull(creada);
        assertEquals("OT-2026-0006", creada.getCodigo());
        assertEquals(EstadoOrden.CREADA, creada.getEstado());
        assertEquals(usuarioPlanner, creada.getCreadoPor());

        ArgumentCaptor<HistorialEstadoOrden> histCaptor = ArgumentCaptor.forClass(HistorialEstadoOrden.class);
        verify(historialRepository).save(histCaptor.capture());
        HistorialEstadoOrden hist = histCaptor.getValue();
        assertNull(hist.getEstadoAnterior());
        assertEquals(EstadoOrden.CREADA, hist.getEstadoNuevo());
        assertEquals(usuarioPlanner, hist.getUsuario());
    }

    @Test
    @DisplayName("Usuario no PLANNER ni sistema intentando crear orden lanza AccesoDenegadoException")
    void crearOrdenUsuarioNoAutorizadoLanzaExcepcion() {
        OrdenTrabajoForm form = new OrdenTrabajoForm(10L, TipoMantenimiento.PREVENTIVO, Prioridad.MEDIA, "Desc", LocalDate.now(), null);

        assertThrows(AccesoDenegadoException.class, () ->
                ordenTrabajoService.crearOrden(form, usuarioTecnico1));
        verify(ordenTrabajoRepository, never()).save(any());
    }

    @Test
    @DisplayName("Crear orden con equipo inactivo lanza ReglaNegocioException")
    void crearOrdenEquipoInactivoLanzaExcepcion() {
        equipoActivo.setActivo(false);
        when(equipoRepository.findById(10L)).thenReturn(Optional.of(equipoActivo));

        OrdenTrabajoForm form = new OrdenTrabajoForm(10L, TipoMantenimiento.PREVENTIVO, Prioridad.MEDIA, "Desc", LocalDate.now(), null);

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class, () ->
                ordenTrabajoService.crearOrden(form, usuarioPlanner));
        assertTrue(ex.getMessage().contains("inactivo"));
    }

    @Test
    @DisplayName("Crear orden CORRECTIVA sin fechaFalla lanza ReglaNegocioException")
    void crearOrdenCorrectivaSinFechaFallaLanzaExcepcion() {
        when(equipoRepository.findById(10L)).thenReturn(Optional.of(equipoActivo));

        OrdenTrabajoForm form = new OrdenTrabajoForm(10L, TipoMantenimiento.CORRECTIVO, Prioridad.MEDIA, "Desc", LocalDate.now(), null);

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class, () ->
                ordenTrabajoService.crearOrden(form, usuarioPlanner));
        assertTrue(ex.getMessage().contains("fecha y hora de la falla es obligatoria"));
    }

    // ---------------------------------------------------------
    // 3. APROBAR Y RECHAZAR (SUPERVISOR)
    // ---------------------------------------------------------
    @Test
    @DisplayName("Aprobar orden en CREADA por SUPERVISOR pasa a APROBADA y registra historial")
    void aprobarOrdenPorSupervisorExitoso() {
        OrdenTrabajo orden = new OrdenTrabajo();
        orden.setId(100L);
        orden.setEstado(EstadoOrden.CREADA);

        when(ordenTrabajoRepository.findById(100L)).thenReturn(Optional.of(orden));
        when(ordenTrabajoRepository.save(any(OrdenTrabajo.class))).thenAnswer(inv -> inv.getArgument(0));

        OrdenTrabajo aprobada = ordenTrabajoService.aprobar(100L, usuarioSupervisor);

        assertEquals(EstadoOrden.APROBADA, aprobada.getEstado());
        verify(historialRepository).save(any(HistorialEstadoOrden.class));
    }

    @Test
    @DisplayName("Rechazar sin motivo lanza ReglaNegocioException")
    void rechazarSinMotivoLanzaExcepcion() {
        assertThrows(ReglaNegocioException.class, () ->
                ordenTrabajoService.rechazar(100L, "   ", usuarioSupervisor));
    }

    @Test
    @DisplayName("Rechazar con motivo por SUPERVISOR pasa a RECHAZADA y registra motivo en historial")
    void rechazarConMotivoExitoso() {
        OrdenTrabajo orden = new OrdenTrabajo();
        orden.setId(100L);
        orden.setEstado(EstadoOrden.CREADA);

        when(ordenTrabajoRepository.findById(100L)).thenReturn(Optional.of(orden));
        when(ordenTrabajoRepository.save(any(OrdenTrabajo.class))).thenAnswer(inv -> inv.getArgument(0));

        OrdenTrabajo rech = ordenTrabajoService.rechazar(100L, "Falta presupuesto asignado", usuarioSupervisor);

        assertEquals(EstadoOrden.RECHAZADA, rech.getEstado());
        assertEquals("Falta presupuesto asignado", rech.getMotivoRechazo());

        ArgumentCaptor<HistorialEstadoOrden> captor = ArgumentCaptor.forClass(HistorialEstadoOrden.class);
        verify(historialRepository).save(captor.capture());
        assertEquals("Falta presupuesto asignado", captor.getValue().getComentario());
    }

    // ---------------------------------------------------------
    // 4. ASIGNAR TÉCNICO (PLANNER)
    // ---------------------------------------------------------
    @Test
    @DisplayName("Asignar técnico por PLANNER en orden APROBADA no cambia de estado y guarda técnico")
    void asignarTecnicoExitoso() {
        OrdenTrabajo orden = new OrdenTrabajo();
        orden.setId(100L);
        orden.setEstado(EstadoOrden.APROBADA);

        when(ordenTrabajoRepository.findById(100L)).thenReturn(Optional.of(orden));
        when(usuarioRepository.findById(3L)).thenReturn(Optional.of(usuarioTecnico1));
        when(ordenTrabajoRepository.save(any(OrdenTrabajo.class))).thenAnswer(inv -> inv.getArgument(0));

        OrdenTrabajo asignada = ordenTrabajoService.asignarTecnico(100L, 3L, usuarioPlanner);

        assertEquals(EstadoOrden.APROBADA, asignada.getEstado());
        assertEquals(usuarioTecnico1, asignada.getTecnico());
        verify(historialRepository).save(any(HistorialEstadoOrden.class));
    }

    @Test
    @DisplayName("Asignar técnico en orden no APROBADA lanza ReglaNegocioException")
    void asignarTecnicoEstadoInvalidoLanzaExcepcion() {
        OrdenTrabajo orden = new OrdenTrabajo();
        orden.setId(100L);
        orden.setEstado(EstadoOrden.CREADA);

        when(ordenTrabajoRepository.findById(100L)).thenReturn(Optional.of(orden));

        assertThrows(ReglaNegocioException.class, () ->
                ordenTrabajoService.asignarTecnico(100L, 3L, usuarioPlanner));
    }

    // ---------------------------------------------------------
    // 5. INICIAR EJECUCIÓN (TECNICO ASIGNADO)
    // ---------------------------------------------------------
    @Test
    @DisplayName("Iniciar ejecución por técnico asignado congela tarifaHora y pone equipo en mantenimiento si es correctiva")
    void iniciarEjecucionTecnicoAsignadoExitoso() {
        OrdenTrabajo orden = new OrdenTrabajo();
        orden.setId(100L);
        orden.setEstado(EstadoOrden.APROBADA);
        orden.setTipo(TipoMantenimiento.CORRECTIVO);
        orden.setEquipo(equipoActivo);
        orden.setTecnico(usuarioTecnico1);

        when(ordenTrabajoRepository.findById(100L)).thenReturn(Optional.of(orden));
        when(ordenTrabajoRepository.save(any(OrdenTrabajo.class))).thenAnswer(inv -> inv.getArgument(0));

        OrdenTrabajo iniciada = ordenTrabajoService.iniciarEjecucion(100L, usuarioTecnico1);

        assertEquals(EstadoOrden.EN_EJECUCION, iniciada.getEstado());
        assertNotNull(iniciada.getFechaInicio());
        assertEquals(tarifaHoraConfig, iniciada.getTarifaHora());
        assertEquals(EstadoEquipo.EN_MANTENIMIENTO, equipoActivo.getEstado());
        verify(equipoRepository).save(equipoActivo);
    }

    @Test
    @DisplayName("Técnico distinto al asignado intentando iniciar ejecución recibe AccesoDenegadoException")
    void tecnicoDistintoAlAsignadoRecibeAccesoDenegado() {
        OrdenTrabajo orden = new OrdenTrabajo();
        orden.setId(100L);
        orden.setEstado(EstadoOrden.APROBADA);
        orden.setTecnico(usuarioTecnico1);

        when(ordenTrabajoRepository.findById(100L)).thenReturn(Optional.of(orden));

        assertThrows(AccesoDenegadoException.class, () ->
                ordenTrabajoService.iniciarEjecucion(100L, usuarioTecnico2));
    }

    // ---------------------------------------------------------
    // 6. GESTIÓN DE REPUESTOS (ACUMULACIÓN Y PRECIO CONGELADO)
    // ---------------------------------------------------------
    @Test
    @DisplayName("Agregar repuesto nuevo congela precio; agregar repuesto ya existente acumula cantidad y usa precio congelado")
    void agregarRepuestoAcumulaCantidadYCongelaPrecio() {
        OrdenTrabajo orden = new OrdenTrabajo();
        orden.setId(100L);
        orden.setEstado(EstadoOrden.EN_EJECUCION);
        orden.setTecnico(usuarioTecnico1);

        Repuesto repuesto = new Repuesto("REP-01", "Filtro", "UND", new BigDecimal("50.00"), true);
        repuesto.setId(50L);

        when(ordenTrabajoRepository.findById(100L)).thenReturn(Optional.of(orden));
        when(repuestoRepository.findById(50L)).thenReturn(Optional.of(repuesto));

        // 1. Primer agregado: repuesto no está en la orden todavía
        when(ordenRepuestoRepository.findByOrdenIdAndRepuestoId(100L, 50L)).thenReturn(Optional.empty());
        when(ordenRepuestoRepository.save(any(OrdenRepuesto.class))).thenAnswer(inv -> inv.getArgument(0));

        OrdenRepuesto primeraLinea = ordenTrabajoService.agregarRepuesto(100L, 50L, new BigDecimal("2.00"), usuarioTecnico1);
        assertEquals(new BigDecimal("2.00"), primeraLinea.getCantidad());
        assertEquals(new BigDecimal("50.00"), primeraLinea.getCostoUnitario());
        assertEquals(new BigDecimal("100.00"), primeraLinea.getSubtotal());

        // 2. Simulamos que el repuesto subió de precio en el catálogo a 80.00
        repuesto.setCostoUnitario(new BigDecimal("80.00"));

        // 3. Segundo agregado: repuesto ya existe en la orden con costo 50.00
        when(ordenRepuestoRepository.findByOrdenIdAndRepuestoId(100L, 50L)).thenReturn(Optional.of(primeraLinea));

        OrdenRepuesto segundaLinea = ordenTrabajoService.agregarRepuesto(100L, 50L, new BigDecimal("3.00"), usuarioTecnico1);

        // La cantidad total es 2 + 3 = 5, y el costo unitario debe mantenerse en 50.00 (subtotal = 250.00)
        assertEquals(new BigDecimal("5.00"), segundaLinea.getCantidad());
        assertEquals(new BigDecimal("50.00"), segundaLinea.getCostoUnitario());
        assertEquals(new BigDecimal("250.00"), segundaLinea.getSubtotal());
    }

    // ---------------------------------------------------------
    // 7. FINALIZAR Y DEVOLVER
    // ---------------------------------------------------------
    @Test
    @DisplayName("Finalizar ejecución valida horas trabajadas > 0 y pasa a EJECUTADA")
    void finalizarEjecucionExitoso() {
        OrdenTrabajo orden = new OrdenTrabajo();
        orden.setId(100L);
        orden.setEstado(EstadoOrden.EN_EJECUCION);
        orden.setTecnico(usuarioTecnico1);

        FinalizarOrdenForm form = new FinalizarOrdenForm(new BigDecimal("8.50"), new BigDecimal("10.00"), "Trabajo culminado");

        when(ordenTrabajoRepository.findById(100L)).thenReturn(Optional.of(orden));
        when(ordenTrabajoRepository.save(any(OrdenTrabajo.class))).thenAnswer(inv -> inv.getArgument(0));

        OrdenTrabajo fin = ordenTrabajoService.finalizarEjecucion(100L, form, usuarioTecnico1);

        assertEquals(EstadoOrden.EJECUTADA, fin.getEstado());
        assertNotNull(fin.getFechaFin());
        assertEquals(new BigDecimal("8.50"), fin.getHorasTrabajadas());
        assertEquals(new BigDecimal("10.00"), fin.getHorasParada());
    }

    @Test
    @DisplayName("Devolver a ejecución por SUPERVISOR requiere comentario obligatorio")
    void devolverAEjecucionExigeComentario() {
        assertThrows(ReglaNegocioException.class, () ->
                ordenTrabajoService.devolverAEjecucion(100L, "   ", usuarioSupervisor));
    }

    // ---------------------------------------------------------
    // 8. CIERRE TRANSACCIONAL Y CÁLCULO EXACTO DE COSTOS
    // ---------------------------------------------------------
    @Test
    @DisplayName("Cerrar orden por SUPERVISOR calcula costoRepuestos, costoManoObra y costoTotal exactamente, y restaura equipo a OPERATIVO")
    void cerrarOrdenCalculoCostoExacto() {
        equipoActivo.setEstado(EstadoEquipo.EN_MANTENIMIENTO);

        OrdenTrabajo orden = new OrdenTrabajo();
        orden.setId(100L);
        orden.setEstado(EstadoOrden.EJECUTADA);
        orden.setEquipo(equipoActivo);
        orden.setHorasTrabajadas(new BigDecimal("10.00"));
        orden.setTarifaHora(new BigDecimal("45.00"));

        Repuesto r1 = new Repuesto("R1", "Filtro", "UND", new BigDecimal("100.00"), true);
        Repuesto r2 = new Repuesto("R2", "Bomba", "UND", new BigDecimal("300.00"), true);
        List<OrdenRepuesto> lineas = List.of(
                new OrdenRepuesto(orden, r1, new BigDecimal("2.00"), new BigDecimal("100.00"), new BigDecimal("200.00")),
                new OrdenRepuesto(orden, r2, new BigDecimal("1.00"), new BigDecimal("300.00"), new BigDecimal("300.00"))
        );

        when(ordenTrabajoRepository.findById(100L)).thenReturn(Optional.of(orden));
        when(ordenRepuestoRepository.findByOrdenId(100L)).thenReturn(lineas);
        when(ordenTrabajoRepository.save(any(OrdenTrabajo.class))).thenAnswer(inv -> inv.getArgument(0));

        OrdenTrabajo cerrada = ordenTrabajoService.cerrarOrden(100L, usuarioSupervisor);

        assertEquals(EstadoOrden.CERRADA, cerrada.getEstado());
        assertEquals(usuarioSupervisor, cerrada.getCerradoPor());
        assertNotNull(cerrada.getFechaCierre());

        // Costo repuestos = 200 + 300 = 500.00
        assertEquals(new BigDecimal("500.00"), cerrada.getCostoRepuestos());
        // Costo mano obra = 10.00 * 45.00 = 450.00
        assertEquals(new BigDecimal("450.00"), cerrada.getCostoManoObra());
        // Costo total = 500.00 + 450.00 = 950.00
        assertEquals(new BigDecimal("950.00"), cerrada.getCostoTotal());

        // El equipo debe haber pasado de EN_MANTENIMIENTO a OPERATIVO
        assertEquals(EstadoEquipo.OPERATIVO, equipoActivo.getEstado());
        verify(equipoRepository).save(equipoActivo);
    }

    // ---------------------------------------------------------
    // 9. CÁLCULO DE VENCIDAS, FILTROS CON SPECIFICATION Y MIS ÓRDENES
    // ---------------------------------------------------------
    @Test
    @DisplayName("esVencida retorna true solo si fechaProgramada es anterior a hoy y no está CERRADA ni RECHAZADA")
    void esVencidaCalculoCorrecto() {
        OrdenTrabajo ot = new OrdenTrabajo();
        ot.setEstado(EstadoOrden.CREADA);
        ot.setFechaProgramada(LocalDate.now().minusDays(2));
        assertTrue(ordenTrabajoService.esVencida(ot));

        ot.setFechaProgramada(LocalDate.now().plusDays(2));
        assertFalse(ordenTrabajoService.esVencida(ot));

        // En estado CERRADA no cuenta como vencida aunque fecha sea pasada
        ot.setFechaProgramada(LocalDate.now().minusDays(5));
        ot.setEstado(EstadoOrden.CERRADA);
        assertFalse(ordenTrabajoService.esVencida(ot));

        ot.setEstado(EstadoOrden.RECHAZADA);
        assertFalse(ordenTrabajoService.esVencida(ot));
    }

    @Test
    @DisplayName("Listar órdenes con filtro nulo o con parámetros delega a Specification y Sort")
    void listarOrdenesConSpecification() {
        when(ordenTrabajoRepository.findAll(ArgumentMatchers.<Specification<OrdenTrabajo>>any(), any(Sort.class)))
                .thenReturn(List.of());

        List<OrdenTrabajo> sinFiltro = ordenTrabajoService.listarOrdenes(null);
        List<OrdenTrabajo> conFiltro = ordenTrabajoService.listarOrdenes(
                new FiltroOrdenForm(EstadoOrden.CREADA, null, Prioridad.ALTA, 10L, null, LocalDate.now().minusDays(7), null));

        assertNotNull(sinFiltro);
        assertNotNull(conFiltro);
        verify(ordenTrabajoRepository, times(2))
                .findAll(ArgumentMatchers.<Specification<OrdenTrabajo>>any(), any(Sort.class));
    }

    @Test
    @DisplayName("Técnico intentando listar órdenes de otro técnico recibe AccesoDenegadoException")
    void listarMisOrdenesOtroTecnicoLanzaExcepcion() {
        assertThrows(AccesoDenegadoException.class, () ->
                ordenTrabajoService.listarMisOrdenes(4L, usuarioTecnico1));
    }
}
