package com.agroalert.sie.seguridad;

import com.agroalert.sie.excepcion.AccesoDenegadoException;
import com.agroalert.sie.modelo.Rol;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Arrays;

@Component
public class AuthInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }

        HttpSession session = request.getSession(false);
        SesionUsuario usuario = (session != null) ? (SesionUsuario) session.getAttribute(SesionUsuario.SESSION_KEY) : null;

        if (usuario == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return false;
        }

        RolesPermitidos rolesPermitidos = handlerMethod.getMethodAnnotation(RolesPermitidos.class);
        if (rolesPermitidos == null) {
            rolesPermitidos = handlerMethod.getBeanType().getAnnotation(RolesPermitidos.class);
        }

        if (rolesPermitidos != null) {
            Rol rolUsuario = usuario.rol();
            boolean permitido = Arrays.asList(rolesPermitidos.value()).contains(rolUsuario);
            if (!permitido) {
                throw new AccesoDenegadoException("No tiene los permisos requeridos para acceder a este recurso.");
            }
        }

        return true;
    }
}
