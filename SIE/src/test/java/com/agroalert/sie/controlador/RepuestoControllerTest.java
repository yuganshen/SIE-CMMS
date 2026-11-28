package com.agroalert.sie.controlador;

import com.agroalert.sie.config.WebConfig;
import com.agroalert.sie.excepcion.GlobalExceptionHandler;
import com.agroalert.sie.modelo.Repuesto;
import com.agroalert.sie.modelo.Rol;
import com.agroalert.sie.seguridad.AuthInterceptor;
import com.agroalert.sie.seguridad.SesionUsuario;
import com.agroalert.sie.servicio.RepuestoService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = {RepuestoController.class, GlobalExceptionHandler.class})
@Import({WebConfig.class, AuthInterceptor.class})
class RepuestoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RepuestoService repuestoService;

    @Test
    @DisplayName("GET /repuestos denegado para Técnico (403 Forbidden)")
    void getRepuestosDenegadoParaTecnico() throws Exception {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(SesionUsuario.SESSION_KEY, new SesionUsuario(1L, "tecnico1", "Técnico 1", Rol.TECNICO));

        mockMvc.perform(get("/repuestos").session(session))
                .andExpect(status().isForbidden())
                .andExpect(view().name("error/403"));
    }

    @Test
    @DisplayName("GET /repuestos permitido para Planner")
    void getRepuestosPermitidoParaPlanner() throws Exception {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(SesionUsuario.SESSION_KEY, new SesionUsuario(2L, "planner", "Planner", Rol.PLANNER));

        when(repuestoService.listarActivos(any())).thenReturn(List.of(
                new Repuesto("REP-001", "Filtro Aceite", "UND", new BigDecimal("50.00"), true)
        ));

        mockMvc.perform(get("/repuestos").session(session))
                .andExpect(status().isOk())
                .andExpect(view().name("repuestos/lista"))
                .andExpect(model().attributeExists("repuestos"));
    }

    @Test
    @DisplayName("POST /repuestos/nuevo registra repuesto y redirige a lista")
    void postRepuestoNuevo() throws Exception {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(SesionUsuario.SESSION_KEY, new SesionUsuario(2L, "planner", "Planner", Rol.PLANNER));

        mockMvc.perform(post("/repuestos/nuevo")
                        .session(session)
                        .param("codigo", "REP-999")
                        .param("descripcion", "Sensor de Flujo")
                        .param("unidad", "UND")
                        .param("costoUnitario", "350.00"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/repuestos"))
                .andExpect(flash().attributeExists("mensajeExito"));
    }
}
