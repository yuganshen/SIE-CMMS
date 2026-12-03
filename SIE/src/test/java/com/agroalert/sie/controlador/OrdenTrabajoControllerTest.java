package com.agroalert.sie.controlador;

import com.agroalert.sie.config.WebConfig;
import com.agroalert.sie.excepcion.GlobalExceptionHandler;
import com.agroalert.sie.modelo.*;
import com.agroalert.sie.repositorio.UsuarioRepository;
import com.agroalert.sie.seguridad.AuthInterceptor;
import com.agroalert.sie.seguridad.SesionUsuario;
import com.agroalert.sie.servicio.EquipoService;
import com.agroalert.sie.servicio.OrdenTrabajoService;
import com.agroalert.sie.servicio.RepuestoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(controllers = {OrdenTrabajoController.class, GlobalExceptionHandler.class})
@Import({WebConfig.class, AuthInterceptor.class})
class OrdenTrabajoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean private OrdenTrabajoService ordenTrabajoService;
    @MockitoBean private EquipoService equipoService;
    @MockitoBean private RepuestoService repuestoService;
    @MockitoBean private UsuarioRepository usuarioRepository;

    private MockHttpSession sesion(Rol rol, Long id, String username) {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(SesionUsuario.SESSION_KEY, new SesionUsuario(id, username, username, rol));
        return session;
    }

    private Usuario usuario(Long id, Rol rol) {
        Usuario usuario = new Usuario(username(rol), "Usuario " + rol, "hash", rol, true, LocalDateTime.now());
        usuario.setId(id);
        return usuario;
    }

    private String username(Rol rol) {
        return rol == Rol.TECNICO ? "tecnico1" : rol.name().toLowerCase();
    }

    private OrdenTrabajo orden(Long id, Usuario tecnico) {
        Equipo equipo = new Equipo("CAM-001", "Camión", TipoEquipo.CAMION, "Tajo", Criticidad.ALTA,
                EstadoEquipo.OPERATIVO, BigDecimal.ZERO, true, LocalDateTime.now());
        equipo.setId(1L);
        OrdenTrabajo orden = new OrdenTrabajo();
        orden.setId(id);
        orden.setCodigo("OT-2026-0001");
        orden.setEquipo(equipo);
        orden.setTipo(TipoMantenimiento.CORRECTIVO);
        orden.setPrioridad(Prioridad.ALTA);
        orden.setDescripcion("Cambio de componentes");
        orden.setEstado(EstadoOrden.APROBADA);
        orden.setFechaProgramada(LocalDate.now().minusDays(1));
        orden.setTecnico(tecnico);
        orden.setCreadoPor(usuario(10L, Rol.PLANNER));
        orden.setFechaCreacion(LocalDateTime.now());
        return orden;
    }

    @Test
    void getNuevaOrdenComoPlanner() throws Exception {
        when(equipoService.listarActivos()).thenReturn(List.of());
        mockMvc.perform(get("/ordenes/nueva").session(sesion(Rol.PLANNER, 1L, "planner")))
                .andExpect(status().isOk())
                .andExpect(view().name("ordenes/form"));
    }

    @Test
    void getDetalleComoPlanner() throws Exception {
        Usuario tecnico = usuario(3L, Rol.TECNICO);
        OrdenTrabajo orden = orden(20L, tecnico);
        Usuario planner = usuario(1L, Rol.PLANNER);
        when(usuarioRepository.findById(1L)).thenReturn(java.util.Optional.of(planner));
        when(ordenTrabajoService.obtenerPorId(20L, planner)).thenReturn(orden);
        when(ordenTrabajoService.obtenerRepuestosDeOrden(20L)).thenReturn(List.of());
        when(ordenTrabajoService.obtenerHistorial(20L)).thenReturn(List.of());
        when(usuarioRepository.findByRolAndActivoTrue(Rol.TECNICO)).thenReturn(List.of(tecnico));

        mockMvc.perform(get("/ordenes/20").session(sesion(Rol.PLANNER, 1L, "planner")))
                .andExpect(status().isOk())
                .andExpect(view().name("ordenes/detalle"));
    }

    @Test
    void getDetalleComoSupervisor() throws Exception {
        Usuario tecnico = usuario(3L, Rol.TECNICO);
        OrdenTrabajo orden = orden(21L, tecnico);
        Usuario supervisor = usuario(2L, Rol.SUPERVISOR);
        when(usuarioRepository.findById(2L)).thenReturn(java.util.Optional.of(supervisor));
        when(ordenTrabajoService.obtenerPorId(21L, supervisor)).thenReturn(orden);
        when(ordenTrabajoService.obtenerRepuestosDeOrden(21L)).thenReturn(List.of());
        when(ordenTrabajoService.obtenerHistorial(21L)).thenReturn(List.of());

        mockMvc.perform(get("/ordenes/21").session(sesion(Rol.SUPERVISOR, 2L, "supervisor")))
                .andExpect(status().isOk())
                .andExpect(view().name("ordenes/detalle"));
    }

    @Test
    void getDetalleYEjecutarComoTecnicoAsignado() throws Exception {
        Usuario tecnico = usuario(3L, Rol.TECNICO);
        OrdenTrabajo orden = orden(22L, tecnico);
        orden.setEstado(EstadoOrden.EN_EJECUCION);
        when(usuarioRepository.findById(3L)).thenReturn(java.util.Optional.of(tecnico));
        when(ordenTrabajoService.obtenerPorId(22L, tecnico)).thenReturn(orden);
        when(ordenTrabajoService.obtenerRepuestosDeOrden(22L)).thenReturn(List.of());
        when(ordenTrabajoService.obtenerHistorial(22L)).thenReturn(List.of());

        mockMvc.perform(get("/ordenes/22").session(sesion(Rol.TECNICO, 3L, "tecnico1")))
                .andExpect(status().isOk())
                .andExpect(view().name("ordenes/detalle"));

        mockMvc.perform(get("/ordenes/22/ejecutar").session(sesion(Rol.TECNICO, 3L, "tecnico1")))
                .andExpect(status().isOk())
                .andExpect(view().name("ordenes/ejecutar"));
    }
}
