package com.agroalert.sie.servicio;

import com.agroalert.sie.excepcion.ReglaNegocioException;
import com.agroalert.sie.modelo.Rol;
import com.agroalert.sie.modelo.Usuario;
import com.agroalert.sie.repositorio.UsuarioRepository;
import com.agroalert.sie.seguridad.SesionUsuario;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(usuarioRepository, passwordEncoder);
    }

    @Test
    @DisplayName("Autenticación exitosa con usuario activo y contraseña correcta")
    void autenticarExitoso() {
        Usuario usuario = new Usuario("planner", "Planner Mantenimiento", "hash_pass", Rol.PLANNER, true, LocalDateTime.now());
        usuario.setId(1L);

        when(usuarioRepository.findByUsername("planner")).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("123456", "hash_pass")).thenReturn(true);

        SesionUsuario sesion = authService.autenticar("planner", "123456");

        assertNotNull(sesion);
        assertEquals(1L, sesion.id());
        assertEquals("planner", sesion.username());
        assertEquals("Planner Mantenimiento", sesion.nombreCompleto());
        assertEquals(Rol.PLANNER, sesion.rol());
        assertTrue(sesion.esPlanner());
        assertFalse(sesion.esTecnico());
    }

    @Test
    @DisplayName("Autenticación fallida por contraseña incorrecta")
    void autenticarPasswordIncorrecto() {
        Usuario usuario = new Usuario("planner", "Planner Mantenimiento", "hash_pass", Rol.PLANNER, true, LocalDateTime.now());
        usuario.setId(1L);

        when(usuarioRepository.findByUsername("planner")).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("wrong_pass", "hash_pass")).thenReturn(false);

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class, () ->
                authService.autenticar("planner", "wrong_pass")
        );

        assertTrue(ex.getMessage().contains("Credenciales inválidas"));
    }

    @Test
    @DisplayName("Autenticación fallida con usuario inactivo")
    void autenticarUsuarioInactivo() {
        Usuario usuarioInactivo = new Usuario("sistema", "Sistema", "hash_pass", Rol.SUPERVISOR, false, LocalDateTime.now());
        usuarioInactivo.setId(5L);

        when(usuarioRepository.findByUsername("sistema")).thenReturn(Optional.of(usuarioInactivo));

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class, () ->
                authService.autenticar("sistema", "123456")
        );

        assertTrue(ex.getMessage().contains("usuario inactivo"));
        verify(passwordEncoder, never()).matches(anyString(), anyString());
    }

    @Test
    @DisplayName("Autenticación fallida con usuario no existente")
    void autenticarUsuarioNoExiste() {
        when(usuarioRepository.findByUsername("desconocido")).thenReturn(Optional.empty());

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class, () ->
                authService.autenticar("desconocido", "123456")
        );

        assertTrue(ex.getMessage().contains("Credenciales inválidas"));
    }

    @Test
    @DisplayName("Autenticación fallida con campos vacíos o nulos")
    void autenticarCamposVacios() {
        assertThrows(ReglaNegocioException.class, () -> authService.autenticar(null, "123456"));
        assertThrows(ReglaNegocioException.class, () -> authService.autenticar("planner", ""));
        assertThrows(ReglaNegocioException.class, () -> authService.autenticar("   ", "123456"));
    }
}
