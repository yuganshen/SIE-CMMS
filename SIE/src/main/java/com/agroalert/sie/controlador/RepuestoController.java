package com.agroalert.sie.controlador;

import com.agroalert.sie.dto.RepuestoForm;
import com.agroalert.sie.excepcion.ReglaNegocioException;
import com.agroalert.sie.modelo.Repuesto;
import com.agroalert.sie.modelo.Rol;
import com.agroalert.sie.seguridad.RolesPermitidos;
import com.agroalert.sie.servicio.RepuestoService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/repuestos")
@RolesPermitidos({Rol.PLANNER, Rol.SUPERVISOR})
public class RepuestoController {

    private final RepuestoService repuestoService;

    public RepuestoController(RepuestoService repuestoService) {
        this.repuestoService = repuestoService;
    }

    @GetMapping
    public String listarRepuestos(@RequestParam(required = false) String busqueda,
                                  @RequestParam(required = false) String q,
                                  @RequestParam(required = false) Long editar,
                                  Model model) {
        String filtro = (busqueda != null && !busqueda.isBlank()) ? busqueda : q;
        model.addAttribute("repuestos", repuestoService.listarActivos(filtro));
        model.addAttribute("busqueda", filtro);
        model.addAttribute("unidades", List.of("UND", "JGO", "GLN", "MTR", "KG"));
        if (!model.containsAttribute("repuestoForm")) {
            model.addAttribute("repuestoForm", editar != null
                    ? RepuestoForm.fromEntity(repuestoService.obtenerPorId(editar))
                    : new RepuestoForm());
        }
        model.addAttribute("modoEdicion", editar != null);
        return "repuestos/lista";
    }

    @GetMapping("/nuevo")
    public String mostrarFormularioNuevo(Model model) {
        return listarRepuestos(null, null, null, model);
    }

    @PostMapping("/nuevo")
    public String crearRepuesto(@Valid @ModelAttribute("repuestoForm") RepuestoForm form,
                                BindingResult bindingResult,
                                Model model,
                                RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("repuestos", repuestoService.listarActivos(null));
            model.addAttribute("busqueda", null);
            model.addAttribute("modoEdicion", false);
            return "repuestos/lista";
        }
        try {
            repuestoService.crear(form);
            redirectAttributes.addFlashAttribute("mensajeExito", "Repuesto '" + form.getCodigo() + "' registrado exitosamente.");
            return "redirect:/repuestos";
        } catch (ReglaNegocioException ex) {
            model.addAttribute("error", ex.getMessage());
            model.addAttribute("repuestos", repuestoService.listarActivos(null));
            model.addAttribute("busqueda", null);
            model.addAttribute("modoEdicion", false);
            return "repuestos/lista";
        }
    }

    @GetMapping("/{id}/editar")
    public String mostrarFormularioEditar(@PathVariable Long id, Model model) {
        return listarRepuestos(null, null, id, model);
    }

    @PostMapping("/{id}/editar")
    public String editarRepuesto(@PathVariable Long id,
                                 @Valid @ModelAttribute("repuestoForm") RepuestoForm form,
                                 BindingResult bindingResult,
                                 Model model,
                                 RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("repuestos", repuestoService.listarActivos(null));
            model.addAttribute("busqueda", null);
            model.addAttribute("modoEdicion", true);
            return "repuestos/lista";
        }
        try {
            repuestoService.actualizar(id, form);
            redirectAttributes.addFlashAttribute("mensajeExito", "Repuesto actualizado exitosamente.");
            return "redirect:/repuestos";
        } catch (ReglaNegocioException ex) {
            model.addAttribute("error", ex.getMessage());
            model.addAttribute("repuestos", repuestoService.listarActivos(null));
            model.addAttribute("busqueda", null);
            model.addAttribute("modoEdicion", true);
            return "repuestos/lista";
        }
    }

    @PostMapping("/{id}/desactivar")
    public String desactivarRepuesto(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            repuestoService.desactivar(id);
            redirectAttributes.addFlashAttribute("mensajeExito", "Repuesto desactivado exitosamente.");
        } catch (ReglaNegocioException ex) {
            redirectAttributes.addFlashAttribute("mensajeError", ex.getMessage());
        }
        return "redirect:/repuestos";
    }
}
