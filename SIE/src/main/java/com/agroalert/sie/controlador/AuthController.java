package com.agroalert.sie.controlador;

import com.agroalert.sie.dto.LoginForm;
import com.agroalert.sie.excepcion.ReglaNegocioException;
import com.agroalert.sie.seguridad.SesionUsuario;
import com.agroalert.sie.servicio.AuthService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping("/")
    public String inicio(HttpSession session) {
        SesionUsuario sesion = (session != null) ? (SesionUsuario) session.getAttribute(SesionUsuario.SESSION_KEY) : null;
        if (sesion == null) {
            return "redirect:/login";
        }
        if (sesion.esTecnico()) {
            return "redirect:/mis-ordenes";
        }
        return "redirect:/dashboard";
    }

    @GetMapping("/login")
    public String mostrarLogin(HttpSession session, Model model) {
        if (session != null && session.getAttribute(SesionUsuario.SESSION_KEY) != null) {
            SesionUsuario sesion = (SesionUsuario) session.getAttribute(SesionUsuario.SESSION_KEY);
            if (sesion.esTecnico()) {
                return "redirect:/mis-ordenes";
            }
            return "redirect:/dashboard";
        }
        if (!model.containsAttribute("loginForm")) {
            model.addAttribute("loginForm", new LoginForm());
        }
        return "auth/login";
    }

    @PostMapping("/login")
    public String procesarLogin(@Valid @ModelAttribute("loginForm") LoginForm form,
                                BindingResult bindingResult,
                                HttpSession session,
                                Model model) {
        if (bindingResult.hasErrors()) {
            return "auth/login";
        }
        try {
            SesionUsuario sesion = authService.autenticar(form.getUsername(), form.getPassword());
            session.setAttribute(SesionUsuario.SESSION_KEY, sesion);
            if (sesion.esTecnico()) {
                return "redirect:/mis-ordenes";
            }
            return "redirect:/dashboard";
        } catch (ReglaNegocioException ex) {
            model.addAttribute("error", ex.getMessage());
            return "auth/login";
        }
    }

    @PostMapping("/logout")
    public String logout(HttpSession session) {
        if (session != null) {
            session.invalidate();
        }
        return "redirect:/login";
    }
}
