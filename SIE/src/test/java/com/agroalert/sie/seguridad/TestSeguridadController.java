package com.agroalert.sie.seguridad;

import com.agroalert.sie.modelo.Rol;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;

@Controller
@Profile("test-interceptor")
public class TestSeguridadController {

    @GetMapping("/login")
    @ResponseBody
    public String login() {
        return "login page";
    }

    @GetMapping("/test/recurso-protegido")
    @ResponseBody
    public String protegidoGenerico() {
        return "ok-protegido";
    }

    @GetMapping("/test/planner-only")
    @RolesPermitidos(Rol.PLANNER)
    @ResponseBody
    public String soloPlanner() {
        return "ok-planner";
    }

    @GetMapping("/test/supervisor-only")
    @RolesPermitidos(Rol.SUPERVISOR)
    @ResponseBody
    public String soloSupervisor() {
        return "ok-supervisor";
    }
}
