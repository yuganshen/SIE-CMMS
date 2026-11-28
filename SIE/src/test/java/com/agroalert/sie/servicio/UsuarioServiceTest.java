package com.agroalert.sie.servicio;

import com.agroalert.sie.dto.UsuarioForm;
import com.agroalert.sie.excepcion.ReglaNegocioException;
import com.agroalert.sie.modelo.Rol;
import com.agroalert.sie.modelo.Usuario;
import com.agroalert.sie.repositorio.UsuarioRepository;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    private UsuarioService usuarioService;

    @BeforeEach
    void setUp() {
        usuarioService = new UsuarioService(usuarioRepository, passwordEncoder);
    }

    @Test
    @DisplayName("Crear usuario exitosamente con password encriptado y activo=true")
    void crearUsuarioExitoso() {
        UsuarioForm form = new UsuarioForm(null, "nuevo_user", "Juan Pérez", "pass123", Rol.TECNICO);

        when(usuarioRepository.existsByUsername("nuevo_user")).thenReturn(false);
        when(passwordEncoder.encode("pass123")).thenReturn("hashed_pass");
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Usuario creado = usuarioService.crear(form);

        assertNotNull(creado);
        assertEquals("nuevo_user", creado.getUsername());
        assertEquals("Juan Pérez", creado.getNombreCompleto());
        assertEquals("hashed_pass", creado.getPasswordHash());
        assertEquals(Rol.TECNICO, creado.getRol());
        assertTrue(creado.isActivo());
    }

    @Test
    @DisplayName("Crear usuario con username duplicado lanza ReglaNegocioException")
    void crearUsuarioUsernameDuplicado() {
        UsuarioForm form = new UsuarioForm(null, "planner", "Otro Planner", "pass123", Rol.PLANNER);

        when(usuarioRepository.existsByUsername("planner")).thenReturn(true);

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class, () -> usuarioService.crear(form));

        assertTrue(ex.getMessage().contains("ya se encuentra registrado"));
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    @DisplayName("Crear usuario sin contraseña lanza ReglaNegocioException")
    void crearUsuarioSinPassword() {
        UsuarioForm form = new UsuarioForm(null, "nuevo_user", "Juan Pérez", "   ", Rol.TECNICO);

        when(usuarioRepository.existsByUsername("nuevo_user")).thenReturn(false);

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class, () -> usuarioService.crear(form));

        assertTrue(ex.getMessage().contains("La contraseña es obligatoria"));
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    @DisplayName("Desactivar usuario normal exitosamente")
    void desactivarUsuarioNormal() {
        Usuario usuario = new Usuario("tecnico1", "Técnico 1", "hash", Rol.TECNICO, true, LocalDateTime.now());
        usuario.setId(10L);

        when(usuarioRepository.findById(10L)).thenReturn(Optional.of(usuario));

        usuarioService.desactivar(10L, 2L); // 2L es el supervisor en sesión

        assertFalse(usuario.isActivo());
        verify(usuarioRepository).save(usuario);
    }

    @Test
    @DisplayName("Desactivar al usuario 'sistema' está prohibido y lanza ReglaNegocioException")
    void desactivarUsuarioSistemaProhibido() {
        Usuario usuario = new Usuario("sistema", "Sistema", "hash", Rol.SUPERVISOR, false, LocalDateTime.now());
        usuario.setId(99L);

        when(usuarioRepository.findById(99L)).thenReturn(Optional.of(usuario));

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class, () ->
                usuarioService.desactivar(99L, 2L)
        );

        assertTrue(ex.getMessage().contains("No se puede desactivar al usuario del sistema"));
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    @DisplayName("Desactivar al propio supervisor en sesión está prohibido y lanza ReglaNegocioException")
    void desactivarPropioUsuarioProhibido() {
        Usuario usuario = new Usuario("supervisor", "Supervisor", "hash", Rol.SUPERVISOR, true, LocalDateTime.now());
        usuario.setId(2L);

        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(usuario));

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class, () ->
                usuarioService.desactivar(2L, 2L) // El mismo ID que el de la sesión
        );

        assertTrue(ex.getMessage().contains("No puede desactivar su propio usuario en sesión"));
        verify(usuarioRepository, never()).save(any());
    }
}
