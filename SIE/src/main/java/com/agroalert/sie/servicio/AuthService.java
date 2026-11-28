package com.agroalert.sie.servicio;

import com.agroalert.sie.excepcion.ReglaNegocioException;
import com.agroalert.sie.modelo.Usuario;
import com.agroalert.sie.repositorio.UsuarioRepository;
import com.agroalert.sie.seguridad.SesionUsuario;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public SesionUsuario autenticar(String username, String password) {
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            throw new ReglaNegocioException("El usuario y la contraseña son obligatorios");
        }

        Usuario usuario = usuarioRepository.findByUsername(username.trim())
                .orElseThrow(() -> new ReglaNegocioException("Credenciales inválidas o usuario inactivo"));

        if (!usuario.isActivo()) {
            throw new ReglaNegocioException("Credenciales inválidas o usuario inactivo");
        }

        if (!passwordEncoder.matches(password, usuario.getPasswordHash())) {
            throw new ReglaNegocioException("Credenciales inválidas o usuario inactivo");
        }

        return new SesionUsuario(
                usuario.getId(),
                usuario.getUsername(),
                usuario.getNombreCompleto(),
                usuario.getRol()
        );
    }
}
