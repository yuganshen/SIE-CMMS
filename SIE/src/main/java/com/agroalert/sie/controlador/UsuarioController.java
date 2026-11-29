package com.agroalert.sie.controlador;

import com.agroalert.sie.dto.UsuarioForm;
import com.agroalert.sie.excepcion.ReglaNegocioException;
import com.agroalert.sie.modelo.Rol;
import com.agroalert.sie.modelo.Usuario;
import com.agroalert.sie.seguridad.RolesPermitidos;
import com.agroalert.sie.seguridad.SesionUsuario;
import com.agroalert.sie.servicio.UsuarioService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/usuarios")
@RolesPermitidos(Rol.SUPERVISOR)
public class UsuarioController {

    private final UsuarioService usuarioService;

    public UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @GetMapping
    public String listarUsuarios(@RequestParam(required = false) Long editar,
                                 HttpSession session,
                                 Model model) {
        model.addAttribute("usuarios", usuarioService.listarTodos());
        model.addAttribute("roles", Rol.values());
        SesionUsuario sesion = (SesionUsuario) session.getAttribute(SesionUsuario.SESSION_KEY);
        model.addAttribute("idUsuarioSesion", sesion != null ? sesion.id() : null);
        if (!model.containsAttribute("usuarioForm")) {
            model.addAttribute("usuarioForm", editar != null
                    ? UsuarioForm.fromEntity(usuarioService.obtenerPorId(editar))
                    : new UsuarioForm());
        }
        model.addAttribute("modoEdicion", editar != null);
        return "usuarios/lista";
    }

    @GetMapping("/nuevo")
    public String mostrarFormularioNuevo(Model model) {
        model.addAttribute("usuarioForm", new UsuarioForm());
        model.addAttribute("roles", Rol.values());
        model.addAttribute("usuarios", usuarioService.listarTodos());
        model.addAttribute("modoEdicion", false);
        return "usuarios/lista";
    }

    @PostMapping("/nuevo")
    public String crearUsuario(@Valid @ModelAttribute("usuarioForm") UsuarioForm form,
                               BindingResult bindingResult,
                               Model model,
                               RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("roles", Rol.values());
            return "usuarios/form";
        }
        try {
            usuarioService.crear(form);
            redirectAttributes.addFlashAttribute("mensajeExito", "Usuario '" + form.getUsername() + "' creado exitosamente.");
            return "redirect:/usuarios";
        } catch (ReglaNegocioException ex) {
            model.addAttribute("error", ex.getMessage());
            model.addAttribute("roles", Rol.values());
            model.addAttribute("usuarios", usuarioService.listarTodos());
            model.addAttribute("modoEdicion", false);
            return "usuarios/lista";
        }
    }

    @GetMapping("/{id}/editar")
    public String mostrarFormularioEditar(@PathVariable Long id, Model model) {
        return listarUsuarios(id, null, model);
    }

    @PostMapping("/{id}/editar")
    public String editarUsuario(@PathVariable Long id,
                                @Valid @ModelAttribute("usuarioForm") UsuarioForm form,
                                BindingResult bindingResult,
                                Model model,
                                RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("roles", Rol.values());
            return "usuarios/form";
        }
        try {
            usuarioService.actualizar(id, form);
            redirectAttributes.addFlashAttribute("mensajeExito", "Usuario actualizado exitosamente.");
            return "redirect:/usuarios";
        } catch (ReglaNegocioException ex) {
            model.addAttribute("error", ex.getMessage());
            model.addAttribute("roles", Rol.values());
            model.addAttribute("usuarios", usuarioService.listarTodos());
            model.addAttribute("modoEdicion", true);
            return "usuarios/lista";
        }
    }

    @PostMapping("/{id}/activar")
    public String activarUsuario(@PathVariable Long id,
                                 RedirectAttributes redirectAttributes) {
        usuarioService.activar(id);
        redirectAttributes.addFlashAttribute("mensajeExito", "Usuario activado exitosamente.");
        return "redirect:/usuarios";
    }

    @PostMapping("/{id}/desactivar")
    public String desactivarUsuario(@PathVariable Long id,
                                    HttpSession session,
                                    RedirectAttributes redirectAttributes) {
        SesionUsuario sesion = (session != null) ? (SesionUsuario) session.getAttribute(SesionUsuario.SESSION_KEY) : null;
        Long idSesion = (sesion != null) ? sesion.id() : null;

        try {
            usuarioService.desactivar(id, idSesion);
            redirectAttributes.addFlashAttribute("mensajeExito", "Usuario desactivado exitosamente.");
        } catch (ReglaNegocioException ex) {
            redirectAttributes.addFlashAttribute("mensajeError", ex.getMessage());
        }
        return "redirect:/usuarios";
    }
}
