package com.agroalert.sie.controlador;

import com.agroalert.sie.config.WebConfig;
import com.agroalert.sie.excepcion.GlobalExceptionHandler;
import com.agroalert.sie.modelo.Criticidad;
import com.agroalert.sie.modelo.Equipo;
import com.agroalert.sie.modelo.EstadoEquipo;
import com.agroalert.sie.modelo.EstadoOrden;
import com.agroalert.sie.modelo.OrdenTrabajo;
import com.agroalert.sie.modelo.Prioridad;
import com.agroalert.sie.modelo.Rol;
import com.agroalert.sie.modelo.TipoEquipo;
import com.agroalert.sie.modelo.TipoMantenimiento;
import com.agroalert.sie.modelo.Usuario;
import com.agroalert.sie.seguridad.AuthInterceptor;
import com.agroalert.sie.seguridad.SesionUsuario;
import com.agroalert.sie.servicio.EquipoService;
import com.agroalert.sie.servicio.IndicadorService;
import org.junit.jupiter.api.DisplayName;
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

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = {EquipoController.class, GlobalExceptionHandler.class})
@Import({WebConfig.class, AuthInterceptor.class})
class EquipoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private EquipoService equipoService;

    @MockitoBean
    private IndicadorService indicadorService;

    @Test
    @DisplayName("GET /equipos denegado para Técnico (403 Forbidden)")
    void getEquiposDenegadoParaTecnico() throws Exception {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(SesionUsuario.SESSION_KEY, new SesionUsuario(1L, "tecnico1", "Técnico 1", Rol.TECNICO));

        mockMvc.perform(get("/equipos").session(session))
                .andExpect(status().isForbidden())
                .andExpect(view().name("error/403"));
    }

    @Test
    @DisplayName("GET /equipos permitido para Planner")
    void getEquiposPermitidoParaPlanner() throws Exception {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(SesionUsuario.SESSION_KEY, new SesionUsuario(2L, "planner", "Planner", Rol.PLANNER));

        when(equipoService.listarEquipos(any(), any(), any(), any())).thenReturn(List.of(
                new Equipo("CAM-001", "Camión CAT", TipoEquipo.CAMION, "Tajo", Criticidad.ALTA, EstadoEquipo.OPERATIVO, BigDecimal.ZERO, true, LocalDateTime.now())
        ));

        mockMvc.perform(get("/equipos").session(session))
                .andExpect(status().isOk())
                .andExpect(view().name("equipos/lista"))
                .andExpect(model().attributeExists("equipos"));
    }

    @Test
    @DisplayName("GET /equipos/{id} detalle con historial de órdenes y técnico asignado")
    void getEquipoDetalle() throws Exception {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(SesionUsuario.SESSION_KEY, new SesionUsuario(2L, "planner", "Planner", Rol.PLANNER));

        Equipo equipo = new Equipo("CAM-001", "Camión CAT", TipoEquipo.CAMION, "Tajo", Criticidad.ALTA, EstadoEquipo.OPERATIVO, BigDecimal.ZERO, true, LocalDateTime.now());
        equipo.setId(1L);

        Usuario tecnico = new Usuario("tec1", "Carlos Mendoza", "hash", Rol.TECNICO, true, LocalDateTime.now());
        tecnico.setId(10L);

        OrdenTrabajo ot = new OrdenTrabajo();
        ot.setId(100L);
        ot.setCodigo("OT-2026-0001");
        ot.setEquipo(equipo);
        ot.setTipo(TipoMantenimiento.CORRECTIVO);
        ot.setPrioridad(Prioridad.ALTA);
        ot.setEstado(EstadoOrden.EN_EJECUCION);
        ot.setTecnico(tecnico);
        ot.setFechaProgramada(LocalDate.of(2026, 5, 10));

        when(equipoService.obtenerPorId(1L)).thenReturn(equipo);
        when(equipoService.obtenerHistorialOrdenes(1L)).thenReturn(List.of(ot));

        mockMvc.perform(get("/equipos/1").session(session))
                .andExpect(status().isOk())
                .andExpect(view().name("equipos/detalle"))
                .andExpect(model().attributeExists("equipo", "ordenes"))
                .andExpect(content().string(containsString("Carlos Mendoza")));

        verify(equipoService).obtenerHistorialOrdenes(1L);
    }

    @Test
    @DisplayName("POST /equipos/{id}/horas actualiza horas y redirige al detalle")
    void postActualizarHoras() throws Exception {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(SesionUsuario.SESSION_KEY, new SesionUsuario(2L, "planner", "Planner", Rol.PLANNER));

        mockMvc.perform(post("/equipos/1/horas")
                        .session(session)
                        .param("horas", "1500.50"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/equipos/1"))
                .andExpect(flash().attributeExists("mensajeExito"));
    }
}
