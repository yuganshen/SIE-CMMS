package com.agroalert.sie.controlador;

import com.agroalert.sie.dto.AgregarRepuestoForm;
import com.agroalert.sie.dto.FiltroOrdenForm;
import com.agroalert.sie.dto.FinalizarOrdenForm;
import com.agroalert.sie.dto.OrdenTrabajoForm;
import com.agroalert.sie.excepcion.AccesoDenegadoException;
import com.agroalert.sie.excepcion.ReglaNegocioException;
import com.agroalert.sie.modelo.*;
import com.agroalert.sie.repositorio.UsuarioRepository;
import com.agroalert.sie.seguridad.RolesPermitidos;
import com.agroalert.sie.seguridad.SesionUsuario;
import com.agroalert.sie.servicio.EquipoService;
import com.agroalert.sie.servicio.OrdenTrabajoService;
import com.agroalert.sie.servicio.RepuestoService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.List;

@Controller
public class OrdenTrabajoController {

    private final OrdenTrabajoService ordenTrabajoService;
    private final EquipoService equipoService;
    private final RepuestoService repuestoService;
    private final UsuarioRepository usuarioRepository;

    public OrdenTrabajoController(
            OrdenTrabajoService ordenTrabajoService,
            EquipoService equipoService,
            RepuestoService repuestoService,
            UsuarioRepository usuarioRepository) {
        this.ordenTrabajoService = ordenTrabajoService;
        this.equipoService = equipoService;
        this.repuestoService = repuestoService;
        this.usuarioRepository = usuarioRepository;
    }

    @org.springframework.web.bind.annotation.ModelAttribute
    public void cargarAtributosOrdenes(Model model) {
        if (!model.containsAttribute("equipos")) model.addAttribute("equipos", java.util.Collections.emptyList());
        if (!model.containsAttribute("tipos")) model.addAttribute("tipos", java.util.Arrays.asList(TipoMantenimiento.values()));
        if (!model.containsAttribute("prioridades")) model.addAttribute("prioridades", java.util.Arrays.asList(Prioridad.values()));
    }

    @GetMapping("/ordenes")
    @RolesPermitidos({Rol.PLANNER, Rol.SUPERVISOR})
    public String listarOrdenes(@ModelAttribute("filtro") FiltroOrdenForm filtro, Model model) {
        List<OrdenTrabajo> ordenes = ordenTrabajoService.listarOrdenes(filtro);
        model.addAttribute("ordenes", ordenes);
        model.addAttribute("filtro", filtro);
        cargarCatalogosFiltro(model);
        return "ordenes/lista";
    }

    @GetMapping("/ordenes/nueva")
    @RolesPermitidos({Rol.PLANNER})
    public String mostrarFormularioNueva(Model model) {
        if (!model.containsAttribute("ordenForm")) {
            model.addAttribute("ordenForm", new OrdenTrabajoForm());
        }
        cargarCatalogosFormulario(model);
        return "ordenes/form";
    }

    @PostMapping("/ordenes/nueva")
    @RolesPermitidos({Rol.PLANNER})
    public String crearOrden(
            @Valid @ModelAttribute("ordenForm") OrdenTrabajoForm form,
            BindingResult bindingResult,
            HttpSession session,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            cargarCatalogosFormulario(model);
            return "ordenes/form";
        }

        try {
            Usuario usuario = obtenerUsuarioEnSesion(session);
            OrdenTrabajo creada = ordenTrabajoService.crearOrden(form, usuario);
            redirectAttributes.addFlashAttribute("mensajeExito", "Orden de trabajo " + creada.getCodigo() + " creada exitosamente.");
            return "redirect:/ordenes/" + creada.getId();
        } catch (ReglaNegocioException ex) {
            model.addAttribute("error", ex.getMessage());
            cargarCatalogosFormulario(model);
            return "ordenes/form";
        }
    }

    @GetMapping("/ordenes/{id}")
    @RolesPermitidos({Rol.PLANNER, Rol.SUPERVISOR, Rol.TECNICO})
    public String verDetalle(@PathVariable Long id, HttpSession session, Model model) {
        Usuario usuario = obtenerUsuarioEnSesion(session);
        OrdenTrabajo orden = ordenTrabajoService.obtenerPorId(id, usuario);

        model.addAttribute("orden", orden);
        model.addAttribute("esVencida", ordenTrabajoService.esVencida(orden));
        model.addAttribute("diasVencida", diasVencida(orden));
        model.addAttribute("repuestos", ordenTrabajoService.obtenerRepuestosDeOrden(id));
        model.addAttribute("historial", ordenTrabajoService.obtenerHistorial(id));
        model.addAttribute("tecnicos", usuarioRepository.findByRolAndActivoTrue(Rol.TECNICO));
        model.addAttribute("repuestosCatalogo", repuestoService.listarActivos(null));
        model.addAttribute("agregarRepuestoForm", new AgregarRepuestoForm());
        model.addAttribute("finalizarOrdenForm", new FinalizarOrdenForm());

        return "ordenes/detalle";
    }

    @PostMapping("/ordenes/{id}/aprobar")
    @RolesPermitidos({Rol.SUPERVISOR})
    public String aprobar(@PathVariable Long id, HttpSession session, RedirectAttributes redirectAttributes) {
        try {
            Usuario usuario = obtenerUsuarioEnSesion(session);
            ordenTrabajoService.aprobar(id, usuario);
            redirectAttributes.addFlashAttribute("mensajeExito", "Orden de trabajo aprobada exitosamente.");
        } catch (ReglaNegocioException ex) {
            redirectAttributes.addFlashAttribute("mensajeError", ex.getMessage());
        }
        return "redirect:/ordenes/" + id;
    }

    @PostMapping("/ordenes/{id}/rechazar")
    @RolesPermitidos({Rol.SUPERVISOR})
    public String rechazar(
            @PathVariable Long id,
            @RequestParam(name = "motivoRechazo", required = false) String motivoRechazo,
            @RequestParam(name = "motivo", required = false) String motivo,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        String motivoFinal = (motivoRechazo != null && !motivoRechazo.trim().isEmpty()) ? motivoRechazo : motivo;
        try {
            Usuario usuario = obtenerUsuarioEnSesion(session);
            ordenTrabajoService.rechazar(id, motivoFinal, usuario);
            redirectAttributes.addFlashAttribute("mensajeExito", "Orden de trabajo rechazada.");
        } catch (ReglaNegocioException ex) {
            redirectAttributes.addFlashAttribute("mensajeError", ex.getMessage());
        }
        return "redirect:/ordenes/" + id;
    }

    @PostMapping("/ordenes/{id}/asignar")
    @RolesPermitidos({Rol.PLANNER})
    public String asignarTecnico(
            @PathVariable Long id,
            @RequestParam(name = "tecnicoId", required = false) Long tecnicoId,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        try {
            Usuario usuario = obtenerUsuarioEnSesion(session);
            ordenTrabajoService.asignarTecnico(id, tecnicoId, usuario);
            redirectAttributes.addFlashAttribute("mensajeExito", "Técnico asignado exitosamente.");
        } catch (ReglaNegocioException ex) {
            redirectAttributes.addFlashAttribute("mensajeError", ex.getMessage());
        }
        return "redirect:/ordenes/" + id;
    }

    @GetMapping("/mis-ordenes")
    @RolesPermitidos({Rol.TECNICO})
    public String misOrdenes(HttpSession session, Model model) {
        Usuario usuario = obtenerUsuarioEnSesion(session);
        List<OrdenTrabajo> ordenes = ordenTrabajoService.listarMisOrdenes(usuario.getId(), usuario);
        model.addAttribute("ordenes", ordenes);
        model.addAttribute("porIniciar", ordenes.stream().filter(o -> o.getEstado() == EstadoOrden.APROBADA).count());
        model.addAttribute("enEjercicio", ordenes.stream().filter(o -> o.getEstado() == EstadoOrden.EN_EJECUCION).count());
        model.addAttribute("vencidas", ordenes.stream().filter(ordenTrabajoService::esVencida).count());
        model.addAttribute("finalizadasMes", ordenes.stream().filter(o ->
                (o.getEstado() == EstadoOrden.EJECUTADA || o.getEstado() == EstadoOrden.CERRADA)
                        && o.getFechaCreacion() != null
                        && o.getFechaCreacion().getYear() == LocalDate.now().getYear()
                        && o.getFechaCreacion().getMonthValue() == LocalDate.now().getMonthValue()).count());
        model.addAttribute("pendientes", ordenes.stream().filter(o -> o.getEstado() == EstadoOrden.APROBADA || o.getEstado() == EstadoOrden.EN_EJECUCION).count());
        model.addAttribute("finalizadas", ordenes.stream().filter(o -> o.getEstado() == EstadoOrden.EJECUTADA || o.getEstado() == EstadoOrden.CERRADA).count());
        model.addAttribute("hoy", LocalDate.now());
        return "ordenes/mis-ordenes";
    }

    @GetMapping("/ordenes/{id}/ejecutar")
    @RolesPermitidos({Rol.TECNICO})
    public String mostrarEjecucion(@PathVariable Long id, HttpSession session, Model model) {
        Usuario usuario = obtenerUsuarioEnSesion(session);
        OrdenTrabajo orden = ordenTrabajoService.obtenerPorId(id, usuario);

        model.addAttribute("orden", orden);
        model.addAttribute("esVencida", ordenTrabajoService.esVencida(orden));
        model.addAttribute("diasVencida", diasVencida(orden));
        model.addAttribute("repuestos", ordenTrabajoService.obtenerRepuestosDeOrden(id));
        model.addAttribute("repuestosCatalogo", repuestoService.listarActivos(null));
        model.addAttribute("agregarRepuestoForm", new AgregarRepuestoForm());
        model.addAttribute("finalizarOrdenForm", new FinalizarOrdenForm());
        List<OrdenRepuesto> repuestosOrden = ordenTrabajoService.obtenerRepuestosDeOrden(id);
        model.addAttribute("costoRepuestos", repuestosOrden.stream()
                .map(OrdenRepuesto::getSubtotal).filter(java.util.Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add));
        model.addAttribute("costoManoObra", costoManoObra(orden));
        model.addAttribute("costoTotal", costoManoObra(orden).add(repuestosOrden.stream()
                .map(OrdenRepuesto::getSubtotal).filter(java.util.Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add)));
        model.addAttribute("ahora", java.time.LocalDateTime.now());
        return "ordenes/ejecutar";
    }

    @PostMapping("/ordenes/{id}/iniciar")
    @RolesPermitidos({Rol.TECNICO})
    public String iniciarEjecucion(@PathVariable Long id, HttpSession session, RedirectAttributes redirectAttributes) {
        try {
            Usuario usuario = obtenerUsuarioEnSesion(session);
            ordenTrabajoService.iniciarEjecucion(id, usuario);
            redirectAttributes.addFlashAttribute("mensajeExito", "Ejecución de la orden iniciada correctamente.");
            return "redirect:/ordenes/" + id + "/ejecutar";
        } catch (ReglaNegocioException ex) {
            redirectAttributes.addFlashAttribute("mensajeError", ex.getMessage());
            return "redirect:/ordenes/" + id;
        }
    }

    @PostMapping("/ordenes/{id}/repuestos")
    @RolesPermitidos({Rol.TECNICO})
    public String agregarRepuesto(
            @PathVariable Long id,
            @Valid @ModelAttribute("agregarRepuestoForm") AgregarRepuestoForm form,
            BindingResult bindingResult,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("mensajeError", "Datos del repuesto inválidos. La cantidad debe ser mayor a cero.");
            return "redirect:/ordenes/" + id + "/ejecutar";
        }

        try {
            Usuario usuario = obtenerUsuarioEnSesion(session);
            ordenTrabajoService.agregarRepuesto(id, form, usuario);
            redirectAttributes.addFlashAttribute("mensajeExito", "Repuesto registrado correctamente en la orden.");
        } catch (ReglaNegocioException ex) {
            redirectAttributes.addFlashAttribute("mensajeError", ex.getMessage());
        }
        return "redirect:/ordenes/" + id + "/ejecutar";
    }

    @PostMapping("/ordenes/{id}/repuestos/{rid}/quitar")
    @RolesPermitidos({Rol.TECNICO})
    public String quitarRepuesto(
            @PathVariable Long id,
            @PathVariable("rid") Long repuestoId,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        try {
            Usuario usuario = obtenerUsuarioEnSesion(session);
            ordenTrabajoService.quitarRepuesto(id, repuestoId, usuario);
            redirectAttributes.addFlashAttribute("mensajeExito", "Repuesto retirado correctamente.");
        } catch (ReglaNegocioException ex) {
            redirectAttributes.addFlashAttribute("mensajeError", ex.getMessage());
        }
        return "redirect:/ordenes/" + id + "/ejecutar";
    }

    @PostMapping("/ordenes/{id}/finalizar")
    @RolesPermitidos({Rol.TECNICO})
    public String finalizarEjecucion(
            @PathVariable Long id,
            @Valid @ModelAttribute("finalizarOrdenForm") FinalizarOrdenForm form,
            BindingResult bindingResult,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("mensajeError", "Datos inválidos: horas trabajadas deben ser mayores a cero y horas de parada no negativas.");
            return "redirect:/ordenes/" + id + "/ejecutar";
        }

        try {
            Usuario usuario = obtenerUsuarioEnSesion(session);
            ordenTrabajoService.finalizarEjecucion(id, form, usuario);
            redirectAttributes.addFlashAttribute("mensajeExito", "Orden finalizada exitosamente.");
            return "redirect:/mis-ordenes";
        } catch (ReglaNegocioException ex) {
            redirectAttributes.addFlashAttribute("mensajeError", ex.getMessage());
            return "redirect:/ordenes/" + id + "/ejecutar";
        }
    }

    @PostMapping("/ordenes/{id}/cerrar")
    @RolesPermitidos({Rol.SUPERVISOR})
    public String cerrarOrden(@PathVariable Long id, HttpSession session, RedirectAttributes redirectAttributes) {
        try {
            Usuario usuario = obtenerUsuarioEnSesion(session);
            ordenTrabajoService.cerrarOrden(id, usuario);
            redirectAttributes.addFlashAttribute("mensajeExito", "Orden de trabajo cerrada y liquidada exitosamente.");
        } catch (ReglaNegocioException ex) {
            redirectAttributes.addFlashAttribute("mensajeError", ex.getMessage());
        }
        return "redirect:/ordenes/" + id;
    }

    @PostMapping("/ordenes/{id}/devolver")
    @RolesPermitidos({Rol.SUPERVISOR})
    public String devolverAEjecucion(
            @PathVariable Long id,
            @RequestParam(name = "comentario", required = false) String comentario,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        try {
            Usuario usuario = obtenerUsuarioEnSesion(session);
            ordenTrabajoService.devolverAEjecucion(id, comentario, usuario);
            redirectAttributes.addFlashAttribute("mensajeExito", "Orden devuelta a ejecución.");
        } catch (ReglaNegocioException ex) {
            redirectAttributes.addFlashAttribute("mensajeError", ex.getMessage());
        }
        return "redirect:/ordenes/" + id;
    }

    private long diasVencida(OrdenTrabajo orden) {
        if (orden == null || orden.getFechaProgramada() == null || !ordenTrabajoService.esVencida(orden)) return 0;
        return ChronoUnit.DAYS.between(orden.getFechaProgramada(), LocalDate.now());
    }

    private BigDecimal costoManoObra(OrdenTrabajo orden) {
        if (orden.getHorasTrabajadas() == null) return BigDecimal.ZERO;
        BigDecimal tarifa = orden.getTarifaHora() != null ? orden.getTarifaHora() : BigDecimal.ZERO;
        return orden.getHorasTrabajadas().multiply(tarifa);
    }

    private Usuario obtenerUsuarioEnSesion(HttpSession session) {
        SesionUsuario sesion = (session != null) ? (SesionUsuario) session.getAttribute(SesionUsuario.SESSION_KEY) : null;
        if (sesion == null) {
            throw new AccesoDenegadoException("No hay una sesión activa.");
        }
        return usuarioRepository.findById(sesion.id())
                .orElseThrow(() -> new AccesoDenegadoException("Usuario de sesión no encontrado en base de datos."));
    }

    private void cargarCatalogosFiltro(Model model) {
        List<?> equiposActivos = equipoService.listarActivos();
        List<?> tecnicosActivos = usuarioRepository.findByRolAndActivoTrue(Rol.TECNICO);
        model.addAttribute("equipos", equiposActivos != null ? equiposActivos : List.of());
        model.addAttribute("tecnicos", tecnicosActivos != null ? tecnicosActivos : List.of());
        model.addAttribute("estados", Arrays.asList(EstadoOrden.values()));
        model.addAttribute("tipos", Arrays.asList(TipoMantenimiento.values()));
        model.addAttribute("prioridades", Arrays.asList(Prioridad.values()));
    }

    private void cargarCatalogosFormulario(Model model) {
        List<?> equiposActivos = equipoService.listarActivos();
        model.addAttribute("equipos", equiposActivos == null ? java.util.Collections.emptyList() : equiposActivos);
        model.addAttribute("tipos", Arrays.asList(TipoMantenimiento.values()));
        model.addAttribute("prioridades", Arrays.asList(Prioridad.values()));
    }
}
