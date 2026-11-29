package com.agroalert.sie.servicio;

import com.agroalert.sie.modelo.*;
import com.agroalert.sie.repositorio.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PlanPreventivoServiceTest {
    @Mock PlanPreventivoRepository planRepository;
    @Mock EquipoRepository equipoRepository;
    @Mock OrdenTrabajoRepository ordenRepository;
    @Mock UsuarioRepository usuarioRepository;
    @Mock HistorialEstadoOrdenRepository historialRepository;
    @Mock OrdenTrabajoService ordenTrabajoService;

    private PlanPreventivoService service() { return new PlanPreventivoService(planRepository, equipoRepository, ordenRepository, usuarioRepository, historialRepository, ordenTrabajoService, 7); }

    @Test void generaPorDiasYNoDuplica() {
        Equipo equipo = new Equipo(); equipo.setActivo(true); equipo.setHorasUso(BigDecimal.ZERO);
        PlanPreventivo plan = new PlanPreventivo(equipo, "Cambio aceite", TipoRegla.POR_DIAS, 30, Prioridad.ALTA, LocalDate.now().minusDays(1), null, true);
        plan.setId(1L);
        Usuario sistema = new Usuario(); sistema.setUsername("sistema");
        when(planRepository.findById(1L)).thenReturn(Optional.of(plan));
        when(ordenRepository.existsByPlanIdAndReferenciaVencimiento(eq(1L), anyString())).thenReturn(false);
        when(usuarioRepository.findByUsername("sistema")).thenReturn(Optional.of(sistema));
        when(ordenTrabajoService.generarSiguienteCodigo()).thenReturn("OT-2026-0001");
        when(ordenRepository.saveAndFlush(any(OrdenTrabajo.class))).thenAnswer(i -> i.getArgument(0));

        assertEquals(1, service().generarOrdenDesdePlan(1L));
        assertEquals(LocalDate.now().plusDays(29), plan.getFechaProxima());
        verify(ordenRepository).saveAndFlush(any(OrdenTrabajo.class));
    }

    @Test void generaPorHorasYNoDuplicaAlRepetir() {
        Equipo equipo = new Equipo(); equipo.setActivo(true); equipo.setHorasUso(new BigDecimal("5000"));
        PlanPreventivo plan = new PlanPreventivo(equipo, "Mantenimiento motor", TipoRegla.POR_HORAS, 500, Prioridad.ALTA, null, new BigDecimal("5000"), true);
        plan.setId(2L);
        Usuario sistema = new Usuario(); sistema.setUsername("sistema");
        when(planRepository.findById(2L)).thenReturn(Optional.of(plan));
        when(ordenRepository.existsByPlanIdAndReferenciaVencimiento(eq(2L), eq("H-5000"))).thenReturn(false, true);
        when(usuarioRepository.findByUsername("sistema")).thenReturn(Optional.of(sistema));
        when(ordenTrabajoService.generarSiguienteCodigo()).thenReturn("OT-2026-0002");
        when(ordenRepository.saveAndFlush(any(OrdenTrabajo.class))).thenAnswer(i -> i.getArgument(0));

        PlanPreventivoService service = service();
        assertEquals(1, service.generarOrdenDesdePlan(2L));
        assertEquals(0, service.generarOrdenDesdePlan(2L));
        verify(ordenRepository, times(1)).saveAndFlush(any(OrdenTrabajo.class));
    }
}
