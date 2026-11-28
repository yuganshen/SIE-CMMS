package com.agroalert.sie.controlador;

import com.agroalert.sie.config.WebConfig;
import com.agroalert.sie.excepcion.GlobalExceptionHandler;
import com.agroalert.sie.excepcion.ReglaNegocioException;
import com.agroalert.sie.modelo.Rol;
import com.agroalert.sie.seguridad.AuthInterceptor;
import com.agroalert.sie.seguridad.SesionUsuario;
import com.agroalert.sie.servicio.AuthService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = {AuthController.class, GlobalExceptionHandler.class})
@Import({WebConfig.class, AuthInterceptor.class})
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthService authService;

    @Test
    @DisplayName("GET /login sin sesión retorna vista auth/login")
    void getLoginSinSesion() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(view().name("auth/login"))
                .andExpect(model().attributeExists("loginForm"));
    }

    @Test
    @DisplayName("GET /login con sesión activa redirige a dashboard")
    void getLoginConSesionRedirige() throws Exception {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(SesionUsuario.SESSION_KEY, new SesionUsuario(1L, "planner", "Planner", Rol.PLANNER));

        mockMvc.perform(get("/login").session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/dashboard"));
    }

    @Test
    @DisplayName("POST /login exitoso para planner redirige a /dashboard y guarda sesión")
    void postLoginExitosoPlanner() throws Exception {
        when(authService.autenticar("planner", "123456"))
                .thenReturn(new SesionUsuario(1L, "planner", "Planner", Rol.PLANNER));

        mockMvc.perform(post("/login")
                        .param("username", "planner")
                        .param("password", "123456"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/dashboard"))
                .andExpect(request().sessionAttribute(SesionUsuario.SESSION_KEY, org.hamcrest.Matchers.notNullValue()));
    }

    @Test
    @DisplayName("POST /login exitoso para técnico redirige a /mis-ordenes")
    void postLoginExitosoTecnico() throws Exception {
        when(authService.autenticar("tecnico1", "123456"))
                .thenReturn(new SesionUsuario(2L, "tecnico1", "Técnico", Rol.TECNICO));

        mockMvc.perform(post("/login")
                        .param("username", "tecnico1")
                        .param("password", "123456"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/mis-ordenes"));
    }

    @Test
    @DisplayName("POST /login fallido por credenciales inválidas muestra error")
    void postLoginCredencialesInvalidas() throws Exception {
        when(authService.autenticar("planner", "wrong"))
                .thenThrow(new ReglaNegocioException("Credenciales inválidas"));

        mockMvc.perform(post("/login")
                        .param("username", "planner")
                        .param("password", "wrong"))
                .andExpect(status().isOk())
                .andExpect(view().name("auth/login"))
                .andExpect(model().attribute("error", "Credenciales inválidas"));
    }

    @Test
    @DisplayName("POST /logout invalida sesión y redirige a /login")
    void postLogoutInvalidaSesion() throws Exception {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(SesionUsuario.SESSION_KEY, new SesionUsuario(1L, "planner", "Planner", Rol.PLANNER));

        mockMvc.perform(post("/logout").session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }
}
