package com.agroalert.sie.controlador;

import com.agroalert.sie.dto.EquipoForm;
import com.agroalert.sie.excepcion.ReglaNegocioException;
import com.agroalert.sie.modelo.Criticidad;
import com.agroalert.sie.modelo.Equipo;
import com.agroalert.sie.modelo.EstadoEquipo;
import com.agroalert.sie.modelo.OrdenTrabajo;
import com.agroalert.sie.modelo.Rol;
import com.agroalert.sie.modelo.TipoEquipo;
import com.agroalert.sie.seguridad.RolesPermitidos;
import com.agroalert.sie.servicio.EquipoService;
import com.agroalert.sie.servicio.IndicadorService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.List;

@Controller
@RequestMapping("/equipos")
@RolesPermitidos({Rol.PLANNER, Rol.SUPERVISOR})
public class EquipoController {

    private final EquipoService equipoService;
    private final IndicadorService indicadorService;

    public EquipoController(EquipoService equipoService, IndicadorService indicadorService) {
        this.equipoService = equipoService;
        this.indicadorService = indicadorService;
    }

    @GetMapping
    public String listarEquipos(@RequestParam(required = false) TipoEquipo tipo,
                                @RequestParam(required = false) String ubicacion,
                                @RequestParam(required = false) String buscar,
                                @RequestParam(required = false) Criticidad criticidad,
                                @RequestParam(required = false) EstadoEquipo estado,
                                @RequestParam(required = false) Long editarId,
                                Model model) {
        List<Equipo> equipos = equipoService.listarEquipos(tipo, ubicacion, criticidad, estado);
        if (buscar != null && !buscar.trim().isEmpty()) {
            String texto = buscar.trim().toLowerCase();
            equipos = equipos.stream()
                    .filter(e -> e.getCodigo().toLowerCase().contains(texto)
                            || e.getNombre().toLowerCase().contains(texto))
                    .toList();
        }
        model.addAttribute("equipos", equipos);
        model.addAttribute("filtroTipo", tipo);
        model.addAttribute("filtroUbicacion", ubicacion);
        model.addAttribute("filtroBuscar", buscar);
        model.addAttribute("filtroCriticidad", criticidad);
        model.addAttribute("filtroEstado", estado);
        if (!model.containsAttribute("equipoForm")) {
            model.addAttribute("equipoForm", editarId != null
                    ? EquipoForm.fromEntity(equipoService.obtenerPorId(editarId))
                    : new EquipoForm());
        }
        model.addAttribute("modoEdicion", editarId != null);
        cargarEnums(model);
        return "equipos/lista";
    }

    @GetMapping("/{id}")
    public String verDetalle(@PathVariable Long id, Model model) {
        Equipo equipo = equipoService.obtenerPorId(id);
        List<OrdenTrabajo> ordenes = equipoService.obtenerHistorialOrdenes(id);
        model.addAttribute("equipo", equipo);
        model.addAttribute("ordenes", ordenes);
        indicadorService.calcularIndicadores(java.time.LocalDate.now().minusYears(1), java.time.LocalDate.now(), id)
                .stream().findFirst().ifPresent(indicador -> model.addAttribute("indicador", indicador));
        return "equipos/detalle";
    }

    @GetMapping("/nuevo")
    public String mostrarFormularioNuevo(Model model) {
        if (!model.containsAttribute("equipoForm")) {
            model.addAttribute("equipoForm", new EquipoForm());
        }
        cargarEnums(model);
        return "equipos/form";
    }

    @PostMapping("/nuevo")
    public String crearEquipo(@Valid @ModelAttribute("equipoForm") EquipoForm form,
                              BindingResult bindingResult,
                              Model model,
                              RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            cargarEnums(model);
            model.addAttribute("equipos", equipoService.listarEquipos(null, null, null, null));
            model.addAttribute("modoEdicion", false);
            return "equipos/lista";
        }
        try {
            equipoService.crear(form);
            redirectAttributes.addFlashAttribute("mensajeExito", "Equipo '" + form.getCodigo() + "' registrado exitosamente.");
            return "redirect:/equipos";
        } catch (ReglaNegocioException ex) {
            model.addAttribute("error", ex.getMessage());
            model.addAttribute("equipos", equipoService.listarEquipos(null, null, null, null));
            model.addAttribute("modoEdicion", false);
            cargarEnums(model);
            return "equipos/lista";
        }
    }

    @GetMapping("/{id}/editar")
    public String mostrarFormularioEditar(@PathVariable Long id, Model model) {
        return listarEquipos(null, null, null, null, null, id, model);
    }

    @PostMapping("/{id}/editar")
    public String editarEquipo(@PathVariable Long id,
                               @Valid @ModelAttribute("equipoForm") EquipoForm form,
                               BindingResult bindingResult,
                               Model model,
                               RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("equipos", equipoService.listarEquipos(null, null, null, null));
            model.addAttribute("modoEdicion", true);
            cargarEnums(model);
            return "equipos/lista";
        }
        try {
            equipoService.actualizar(id, form);
            redirectAttributes.addFlashAttribute("mensajeExito", "Equipo actualizado exitosamente.");
            return "redirect:/equipos";
        } catch (ReglaNegocioException ex) {
            model.addAttribute("error", ex.getMessage());
            model.addAttribute("equipos", equipoService.listarEquipos(null, null, null, null));
            model.addAttribute("modoEdicion", true);
            cargarEnums(model);
            return "equipos/lista";
        }
    }

    @PostMapping("/{id}/horas")
    public String actualizarHoras(@PathVariable Long id,
                                  @RequestParam(name = "horas", required = false) BigDecimal horas,
                                  @RequestParam(name = "horasUso", required = false) BigDecimal horasUso,
                                  RedirectAttributes redirectAttributes) {
        BigDecimal horasVal = (horas != null) ? horas : horasUso;
        if (horasVal == null) {
            redirectAttributes.addFlashAttribute("mensajeError", "Debe proporcionar el nuevo valor de horas de uso.");
            return "redirect:/equipos/" + id;
        }

        try {
            equipoService.actualizarHorasUso(id, horasVal);
            redirectAttributes.addFlashAttribute("mensajeExito", "Horas de uso actualizadas correctamente a " + horasVal + " hrs.");
        } catch (ReglaNegocioException ex) {
            redirectAttributes.addFlashAttribute("mensajeError", ex.getMessage());
        }
        return "redirect:/equipos/" + id;
    }

    @PostMapping("/{id}/desactivar")
    public String desactivarEquipo(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            equipoService.desactivar(id);
            redirectAttributes.addFlashAttribute("mensajeExito", "Equipo desactivado exitosamente.");
        } catch (ReglaNegocioException ex) {
            redirectAttributes.addFlashAttribute("mensajeError", ex.getMessage());
        }
        return "redirect:/equipos";
    }

    private void cargarEnums(Model model) {
        model.addAttribute("tiposEquipo", TipoEquipo.values());
        model.addAttribute("criticidades", Criticidad.values());
        model.addAttribute("estadosEquipo", EstadoEquipo.values());
    }
}
