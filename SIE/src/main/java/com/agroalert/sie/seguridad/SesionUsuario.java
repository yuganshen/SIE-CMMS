package com.agroalert.sie.seguridad;

import com.agroalert.sie.modelo.Rol;

public record SesionUsuario(
    Long id,
    String username,
    String nombreCompleto,
    Rol rol
) {
    public static final String SESSION_KEY = "usuario";

    public boolean esPlanner() {
        return rol == Rol.PLANNER;
    }

    public boolean esTecnico() {
        return rol == Rol.TECNICO;
    }

    public boolean esSupervisor() {
        return rol == Rol.SUPERVISOR;
    }
}
