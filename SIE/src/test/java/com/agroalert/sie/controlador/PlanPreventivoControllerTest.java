package com.agroalert.sie.controlador;

import com.agroalert.sie.config.WebConfig;
import com.agroalert.sie.excepcion.GlobalExceptionHandler;
import com.agroalert.sie.modelo.Criticidad;
import com.agroalert.sie.modelo.Equipo;
import com.agroalert.sie.modelo.EstadoEquipo;
import com.agroalert.sie.modelo.PlanPreventivo;
import com.agroalert.sie.modelo.Prioridad;
import com.agroalert.sie.modelo.Rol;
import com.agroalert.sie.modelo.TipoEquipo;
import com.agroalert.sie.modelo.TipoRegla;
import com.agroalert.sie.seguridad.AuthInterceptor;
import com.agroalert.sie.seguridad.SesionUsuario;
import com.agroalert.sie.servicio.EquipoService;
import com.agroalert.sie.servicio.PlanPreventivoService;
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
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = {PlanPreventivoController.class, GlobalExceptionHandler.class})
@Import({WebConfig.class, AuthInterceptor.class})
class PlanPreventivoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PlanPreventivoService planService;

    @MockitoBean
    private EquipoService equipoService;

    private MockHttpSession plannerSession() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(SesionUsuario.SESSION_KEY, new SesionUsuario(1L, "planner", "Planner", Rol.PLANNER));
        return session;
    }

    @Test
    @DisplayName("GET /planes renderiza lista con botón Nuevo plan enlazado a /planes#form-plan")
    void getPlanes() throws Exception {
        when(planService.listarPlanes()).thenReturn(List.of());
        when(planService.listarOrdenesVencidas()).thenReturn(List.of());
        when(planService.listarPlanesProximosAVencer()).thenReturn(List.of());
        when(equipoService.listarActivos()).thenReturn(List.of());

        mockMvc.perform(get("/planes").session(plannerSession()))
                .andExpect(status().isOk())
                .andExpect(view().name("planes/lista"))
                .andExpect(content().string(containsString("id=\"form-plan\"")))
                .andExpect(content().string(containsString("/planes#form-plan")));
    }

    @Test
    @DisplayName("GET /planes/nuevo redirige a /planes#form-plan")
    void getNuevoRedirigeAFormularioEnLista() throws Exception {
        mockMvc.perform(get("/planes/nuevo").session(plannerSession()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/planes#form-plan"));
    }

    @Test
    @DisplayName("GET /planes/{id}/editar renderiza planes/lista con el plan cargado y auto-scroll")
    void getEditarRenderizaListaConPlanCargado() throws Exception {
        Equipo equipo = new Equipo("CAM-001", "Camión CAT", TipoEquipo.CAMION, "Tajo", Criticidad.ALTA, EstadoEquipo.OPERATIVO, BigDecimal.ZERO, true, LocalDateTime.now());
        equipo.setId(10L);
        PlanPreventivo plan = new PlanPreventivo(equipo, "Cambio de filtros", TipoRegla.POR_DIAS, 30, Prioridad.ALTA, LocalDate.of(2026, 12, 20), null, true);
        plan.setId(5L);

        when(planService.obtenerPorId(5L)).thenReturn(plan);
        when(planService.listarPlanes()).thenReturn(List.of(plan));
        when(planService.listarOrdenesVencidas()).thenReturn(List.of());
        when(planService.listarPlanesProximosAVencer()).thenReturn(List.of());
        when(equipoService.listarActivos()).thenReturn(List.of(equipo));

        mockMvc.perform(get("/planes/5/editar").session(plannerSession()))
                .andExpect(status().isOk())
                .andExpect(view().name("planes/lista"))
                .andExpect(model().attribute("modoEdicion", true))
                .andExpect(model().attribute("enfocarFormulario", true))
                .andExpect(content().string(containsString("Editar plan")))
                .andExpect(content().string(containsString("Cambio de filtros")));
    }

    @Test
    @DisplayName("POST /planes/nuevo inválido vuelve a planes/lista sin usar plantilla provisional")
    void postNuevoInvalidoVuelveALista() throws Exception {
        when(planService.listarPlanes()).thenReturn(List.of());
        when(planService.listarOrdenesVencidas()).thenReturn(List.of());
        when(planService.listarPlanesProximosAVencer()).thenReturn(List.of());
        when(equipoService.listarActivos()).thenReturn(List.of());

        mockMvc.perform(post("/planes/nuevo").session(plannerSession()))
                .andExpect(status().isOk())
                .andExpect(view().name("planes/lista"))
                .andExpect(model().attribute("enfocarFormulario", true))
                .andExpect(model().hasErrors());
    }
}
