package com.agroalert.sie.controlador;

import com.agroalert.sie.config.WebConfig;
import com.agroalert.sie.excepcion.GlobalExceptionHandler;
import com.agroalert.sie.modelo.Rol;
import com.agroalert.sie.modelo.Usuario;
import com.agroalert.sie.seguridad.AuthInterceptor;
import com.agroalert.sie.seguridad.SesionUsuario;
import com.agroalert.sie.servicio.UsuarioService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = {UsuarioController.class, GlobalExceptionHandler.class})
@Import({WebConfig.class, AuthInterceptor.class})
class UsuarioControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UsuarioService usuarioService;

    @Test
    @DisplayName("GET /usuarios denegado para Planner (403 Forbidden)")
    void getUsuariosDenegadoParaPlanner() throws Exception {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(SesionUsuario.SESSION_KEY, new SesionUsuario(1L, "planner", "Planner", Rol.PLANNER));

        mockMvc.perform(get("/usuarios").session(session))
                .andExpect(status().isForbidden())
                .andExpect(view().name("error/403"));
    }

    @Test
    @DisplayName("GET /usuarios permitido para Supervisor")
    void getUsuariosPermitidoParaSupervisor() throws Exception {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(SesionUsuario.SESSION_KEY, new SesionUsuario(2L, "supervisor", "Supervisor", Rol.SUPERVISOR));

        when(usuarioService.listarTodos()).thenReturn(List.of(
                new Usuario("supervisor", "Supervisor", "hash", Rol.SUPERVISOR, true, LocalDateTime.now())
        ));

        mockMvc.perform(get("/usuarios").session(session))
                .andExpect(status().isOk())
                .andExpect(view().name("usuarios/lista"))
                .andExpect(model().attributeExists("usuarios"));
    }

    @Test
    @DisplayName("POST /usuarios/nuevo con datos válidos crea usuario y redirige")
    void postUsuarioNuevoValido() throws Exception {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(SesionUsuario.SESSION_KEY, new SesionUsuario(2L, "supervisor", "Supervisor", Rol.SUPERVISOR));

        mockMvc.perform(post("/usuarios/nuevo").session(session)
                        .param("username", "tecnico3")
                        .param("nombreCompleto", "Técnico Tres")
                        .param("password", "123456")
                        .param("rol", "TECNICO"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/usuarios"))
                .andExpect(flash().attributeExists("mensajeExito"));
    }
}
