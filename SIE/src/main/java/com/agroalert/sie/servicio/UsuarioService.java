package com.agroalert.sie.servicio;

import com.agroalert.sie.dto.UsuarioForm;
import com.agroalert.sie.excepcion.RecursoNoEncontradoException;
import com.agroalert.sie.excepcion.ReglaNegocioException;
import com.agroalert.sie.modelo.Usuario;
import com.agroalert.sie.repositorio.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<Usuario> listarTodos() {
        return usuarioRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<Usuario> listarActivos() {
        return usuarioRepository.findByActivoTrue();
    }

    @Transactional(readOnly = true)
    public Usuario obtenerPorId(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado con ID: " + id));
    }

    @Transactional
    public Usuario crear(UsuarioForm form) {
        if (form.getUsername() == null || form.getUsername().trim().isEmpty()) {
            throw new ReglaNegocioException("El nombre de usuario es obligatorio.");
        }
        String username = form.getUsername().trim();
        if (usuarioRepository.existsByUsername(username)) {
            throw new ReglaNegocioException("El nombre de usuario '" + username + "' ya se encuentra registrado.");
        }
        if (form.getPassword() == null || form.getPassword().trim().isEmpty()) {
            throw new ReglaNegocioException("La contraseña es obligatoria al crear un usuario.");
        }
        if (form.getRol() == null) {
            throw new ReglaNegocioException("El rol es obligatorio.");
        }

        Usuario usuario = new Usuario();
        usuario.setUsername(username);
        usuario.setNombreCompleto(form.getNombreCompleto() != null ? form.getNombreCompleto().trim() : "");
        usuario.setPasswordHash(passwordEncoder.encode(form.getPassword().trim()));
        usuario.setRol(form.getRol());
        usuario.setActivo(true);
        usuario.setFechaCreacion(LocalDateTime.now());

        return usuarioRepository.save(usuario);
    }

    @Transactional
    public Usuario actualizar(Long id, UsuarioForm form) {
        Usuario usuario = obtenerPorId(id);

        if (form.getUsername() == null || form.getUsername().trim().isEmpty()) {
            throw new ReglaNegocioException("El nombre de usuario es obligatorio.");
        }
        String username = form.getUsername().trim();
        if (usuarioRepository.existsByUsernameAndIdNot(username, id)) {
            throw new ReglaNegocioException("El nombre de usuario '" + username + "' ya está en uso por otro usuario.");
        }
        if (form.getRol() == null) {
            throw new ReglaNegocioException("El rol es obligatorio.");
        }

        usuario.setUsername(username);
        usuario.setNombreCompleto(form.getNombreCompleto() != null ? form.getNombreCompleto().trim() : "");
        usuario.setRol(form.getRol());

        if (form.getPassword() != null && !form.getPassword().trim().isEmpty()) {
            usuario.setPasswordHash(passwordEncoder.encode(form.getPassword().trim()));
        }

        return usuarioRepository.save(usuario);
    }

    @Transactional
    public void activar(Long id) {
        Usuario usuario = obtenerPorId(id);
        usuario.setActivo(true);
        usuarioRepository.save(usuario);
    }

    @Transactional
    public void desactivar(Long id, Long idUsuarioEnSesion) {
        Usuario usuario = obtenerPorId(id);

        if ("sistema".equalsIgnoreCase(usuario.getUsername())) {
            throw new ReglaNegocioException("No se puede desactivar al usuario del sistema.");
        }

        if (idUsuarioEnSesion != null && idUsuarioEnSesion.equals(usuario.getId())) {
            throw new ReglaNegocioException("No puede desactivar su propio usuario en sesión.");
        }

        usuario.setActivo(false);
        usuarioRepository.save(usuario);
    }
}
