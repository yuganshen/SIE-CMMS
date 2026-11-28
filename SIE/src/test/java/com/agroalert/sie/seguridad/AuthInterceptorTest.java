package com.agroalert.sie.seguridad;

import com.agroalert.sie.config.WebConfig;
import com.agroalert.sie.excepcion.GlobalExceptionHandler;
import com.agroalert.sie.modelo.Rol;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = {TestSeguridadController.class, GlobalExceptionHandler.class})
@Import({WebConfig.class, AuthInterceptor.class})
@ActiveProfiles({"dev", "test-interceptor"})
class AuthInterceptorTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("Petición sin sesión redirige a /login")
    void peticionSinSesionRedirigeALogin() throws Exception {
        mockMvc.perform(get("/test/recurso-protegido"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    @DisplayName("Ruta excluida (/login) es accesible sin sesión")
    void rutaLoginAccesibleSinSesion() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(content().string("login page"));
    }

    @Test
    @DisplayName("Petición con sesión válida accede a recurso protegido genérico")
    void peticionConSesionAccedeARecursoProtegido() throws Exception {
        MockHttpSession session = new MockHttpSession();
        SesionUsuario sesionUsuario = new SesionUsuario(1L, "tecnico1", "Técnico 1", Rol.TECNICO);
        session.setAttribute(SesionUsuario.SESSION_KEY, sesionUsuario);

        mockMvc.perform(get("/test/recurso-protegido").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string("ok-protegido"));
    }

    @Test
    @DisplayName("Petición con rol incorrecto devuelve 403 Forbidden")
    void peticionConRolIncorrectoDevuelve403() throws Exception {
        MockHttpSession session = new MockHttpSession();
        SesionUsuario sesionUsuario = new SesionUsuario(2L, "tecnico1", "Técnico 1", Rol.TECNICO);
        session.setAttribute(SesionUsuario.SESSION_KEY, sesionUsuario);

        mockMvc.perform(get("/test/planner-only").session(session))
                .andExpect(status().isForbidden())
                .andExpect(view().name("error/403"))
                .andExpect(model().attributeExists("mensaje", "titulo", "codigo"));
    }

    @Test
    @DisplayName("Petición con rol autorizado accede exitosamente")
    void peticionConRolAutorizadoAccede() throws Exception {
        MockHttpSession session = new MockHttpSession();
        SesionUsuario sesionUsuario = new SesionUsuario(3L, "planner", "Planner Principal", Rol.PLANNER);
        session.setAttribute(SesionUsuario.SESSION_KEY, sesionUsuario);

        mockMvc.perform(get("/test/planner-only").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string("ok-planner"));
    }
}
