package com.agroalert.sie.dto;

import com.agroalert.sie.modelo.Rol;
import com.agroalert.sie.modelo.Usuario;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class UsuarioForm {

    private Long id;

    @NotBlank(message = "El nombre de usuario es obligatorio")
    @Size(max = 50, message = "El nombre de usuario no puede superar 50 caracteres")
    private String username;

    @NotBlank(message = "El nombre completo es obligatorio")
    @Size(max = 100, message = "El nombre completo no puede superar 100 caracteres")
    private String nombreCompleto;

    @Size(max = 100, message = "La contraseña no puede superar 100 caracteres")
    private String password;

    @NotNull(message = "El rol es obligatorio")
    private Rol rol;

    public UsuarioForm() {
    }

    public UsuarioForm(Long id, String username, String nombreCompleto, String password, Rol rol) {
        this.id = id;
        this.username = username;
        this.nombreCompleto = nombreCompleto;
        this.password = password;
        this.rol = rol;
    }

    public static UsuarioForm fromEntity(Usuario usuario) {
        return new UsuarioForm(
                usuario.getId(),
                usuario.getUsername(),
                usuario.getNombreCompleto(),
                null,
                usuario.getRol()
        );
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getNombreCompleto() {
        return nombreCompleto;
    }

    public void setNombreCompleto(String nombreCompleto) {
        this.nombreCompleto = nombreCompleto;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public Rol getRol() {
        return rol;
    }

    public void setRol(Rol rol) {
        this.rol = rol;
    }
}
