package com.agroalert.sie.controlador;

import com.agroalert.sie.dto.PlanPreventivoForm;
import com.agroalert.sie.excepcion.ReglaNegocioException;
import com.agroalert.sie.modelo.PlanPreventivo;
import com.agroalert.sie.modelo.Prioridad;
import com.agroalert.sie.modelo.Rol;
import com.agroalert.sie.modelo.TipoRegla;
import com.agroalert.sie.seguridad.RolesPermitidos;
import com.agroalert.sie.servicio.EquipoService;
import com.agroalert.sie.servicio.PlanPreventivoService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class PlanPreventivoController {
    private final PlanPreventivoService planService;
    private final EquipoService equipoService;

    public PlanPreventivoController(PlanPreventivoService planService, EquipoService equipoService) {
        this.planService = planService;
        this.equipoService = equipoService;
    }

    @GetMapping("/planes")
    @RolesPermitidos({Rol.PLANNER, Rol.SUPERVISOR})
    public String listar(Model model) {
        cargarDatosLista(model);
        if (!model.containsAttribute("planForm")) {
            PlanPreventivoForm form = new PlanPreventivoForm();
            form.setTipoRegla(TipoRegla.POR_DIAS);
            model.addAttribute("planForm", form);
        }
        if (!model.containsAttribute("modoEdicion")) {
            model.addAttribute("modoEdicion", false);
        }
        return "planes/lista";
    }

    @GetMapping("/planes/nuevo")
    @RolesPermitidos({Rol.PLANNER})
    public String nuevo() {
        return "redirect:/planes#form-plan";
    }

    @PostMapping("/planes/nuevo")
    @RolesPermitidos({Rol.PLANNER})
    public String crear(@Valid @ModelAttribute("planForm") PlanPreventivoForm form,
                        BindingResult result,
                        Model model,
                        RedirectAttributes ra) {
        if (result.hasErrors()) {
            cargarDatosLista(model);
            model.addAttribute("modoEdicion", false);
            model.addAttribute("enfocarFormulario", true);
            return "planes/lista";
        }
        try {
            planService.crear(form);
            ra.addFlashAttribute("mensajeExito", "Plan preventivo creado exitosamente.");
            return "redirect:/planes";
        } catch (ReglaNegocioException ex) {
            model.addAttribute("error", ex.getMessage());
            cargarDatosLista(model);
            model.addAttribute("modoEdicion", false);
            model.addAttribute("enfocarFormulario", true);
            return "planes/lista";
        }
    }

    @GetMapping("/planes/{id}/editar")
    @RolesPermitidos({Rol.PLANNER})
    public String editar(@PathVariable Long id, Model model) {
        PlanPreventivo p = planService.obtenerPorId(id);
        PlanPreventivoForm form = new PlanPreventivoForm();
        form.setId(p.getId());
        form.setEquipoId(p.getEquipo().getId());
        form.setDescripcion(p.getDescripcion());
        form.setTipoRegla(p.getTipoRegla());
        form.setFrecuencia(p.getFrecuencia());
        form.setPrioridad(p.getPrioridad());
        form.setFechaProxima(p.getFechaProxima());
        form.setHorasProximas(p.getHorasProximas());
        cargarDatosLista(model);
        model.addAttribute("planForm", form);
        model.addAttribute("modoEdicion", true);
        model.addAttribute("enfocarFormulario", true);
        return "planes/lista";
    }

    @PostMapping("/planes/{id}/editar")
    @RolesPermitidos({Rol.PLANNER})
    public String actualizar(@PathVariable Long id,
                             @Valid @ModelAttribute("planForm") PlanPreventivoForm form,
                             BindingResult result,
                             Model model,
                             RedirectAttributes ra) {
        form.setId(id);
        if (result.hasErrors()) {
            cargarDatosLista(model);
            model.addAttribute("modoEdicion", true);
            model.addAttribute("enfocarFormulario", true);
            return "planes/lista";
        }
        try {
            planService.editar(id, form);
            ra.addFlashAttribute("mensajeExito", "Plan preventivo actualizado exitosamente.");
            return "redirect:/planes";
        } catch (ReglaNegocioException ex) {
            model.addAttribute("error", ex.getMessage());
            cargarDatosLista(model);
            model.addAttribute("modoEdicion", true);
            model.addAttribute("enfocarFormulario", true);
            return "planes/lista";
        }
    }

    @PostMapping("/planes/{id}/activar")
    @RolesPermitidos({Rol.PLANNER})
    public String activar(@PathVariable Long id, RedirectAttributes ra) {
        planService.activar(id);
        ra.addFlashAttribute("mensajeExito", "Plan activado.");
        return "redirect:/planes";
    }

    @PostMapping("/planes/{id}/desactivar")
    @RolesPermitidos({Rol.PLANNER})
    public String desactivar(@PathVariable Long id, RedirectAttributes ra) {
        planService.desactivar(id);
        ra.addFlashAttribute("mensajeExito", "Plan desactivado.");
        return "redirect:/planes";
    }

    @GetMapping("/alertas")
    @RolesPermitidos({Rol.PLANNER, Rol.SUPERVISOR})
    public String alertas(Model model) {
        model.addAttribute("ordenesVencidas", planService.listarOrdenesVencidas());
        model.addAttribute("planesProximos", planService.listarPlanesProximosAVencer());
        return "planes/alertas";
    }

    @PostMapping("/planes/revisar-ahora")
    @RolesPermitidos({Rol.PLANNER, Rol.SUPERVISOR})
    public String revisarAhora(RedirectAttributes ra) {
        int nuevas = planService.revisarTodosLosPlanes();
        ra.addFlashAttribute("mensajeExito", "Se generaron " + nuevas + " órdenes preventivas.");
        return "redirect:/planes";
    }

    private void cargarDatosLista(Model model) {
        model.addAttribute("planes", planService.listarPlanes());
        model.addAttribute("ordenesVencidas", planService.listarOrdenesVencidas());
        model.addAttribute("planesProximos", planService.listarPlanesProximosAVencer());
        cargarCatalogos(model);
    }

    private void cargarCatalogos(Model model) {
        model.addAttribute("equipos", equipoService.listarActivos());
        model.addAttribute("tiposRegla", TipoRegla.values());
        model.addAttribute("prioridades", Prioridad.values());
    }
}
