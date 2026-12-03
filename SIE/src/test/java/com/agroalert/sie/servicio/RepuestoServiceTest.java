package com.agroalert.sie.servicio;

import com.agroalert.sie.dto.RepuestoForm;
import com.agroalert.sie.excepcion.RecursoNoEncontradoException;
import com.agroalert.sie.excepcion.ReglaNegocioException;
import com.agroalert.sie.modelo.Repuesto;
import com.agroalert.sie.repositorio.RepuestoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RepuestoServiceTest {

    @Mock
    private RepuestoRepository repuestoRepository;

    private RepuestoService repuestoService;

    @BeforeEach
    void setUp() {
        repuestoService = new RepuestoService(repuestoRepository);
    }

    @Test
    @DisplayName("Listar activos sin búsqueda delega a Specification")
    void listarActivosSinBusqueda() {
        when(repuestoRepository.findAll(ArgumentMatchers.<Specification<Repuesto>>any())).thenReturn(List.of(
                new Repuesto("REP-001", "Filtro Aceite", "UND", new BigDecimal("50.00"), true)
        ));

        List<Repuesto> resultado = repuestoService.listarActivos(null);

        assertEquals(1, resultado.size());
        verify(repuestoRepository).findAll(ArgumentMatchers.<Specification<Repuesto>>any());
    }

    @Test
    @DisplayName("Listar activos con búsqueda delega a Specification")
    void listarActivosConBusqueda() {
        when(repuestoRepository.findAll(ArgumentMatchers.<Specification<Repuesto>>any())).thenReturn(List.of(
                new Repuesto("REP-001", "Filtro Hidráulico", "UND", new BigDecimal("120.00"), true)
        ));

        List<Repuesto> resultado = repuestoService.listarActivos("filtro");

        assertEquals(1, resultado.size());
        verify(repuestoRepository).findAll(ArgumentMatchers.<Specification<Repuesto>>any());
    }

    @Test
    @DisplayName("Crear repuesto exitoso con datos válidos")
    void crearRepuestoExitoso() {
        RepuestoForm form = new RepuestoForm(null, "REP-100", "Neumático Gigante", "UND", new BigDecimal("45000.00"));

        when(repuestoRepository.existsByCodigo("REP-100")).thenReturn(false);
        when(repuestoRepository.save(any(Repuesto.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Repuesto creado = repuestoService.crear(form);

        assertNotNull(creado);
        assertEquals("REP-100", creado.getCodigo());
        assertEquals("Neumático Gigante", creado.getDescripcion());
        assertEquals("UND", creado.getUnidad());
        assertEquals(new BigDecimal("45000.00"), creado.getCostoUnitario());
        assertTrue(creado.isActivo());
        verify(repuestoRepository).save(any(Repuesto.class));
    }

    @Test
    @DisplayName("Crear repuesto con código duplicado lanza ReglaNegocioException")
    void crearRepuestoCodigoDuplicadoLanzaExcepcion() {
        RepuestoForm form = new RepuestoForm(null, "REP-001", "Filtro", "UND", new BigDecimal("25.00"));

        when(repuestoRepository.existsByCodigo("REP-001")).thenReturn(true);

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class, () -> repuestoService.crear(form));

        assertTrue(ex.getMessage().contains("Ya existe un repuesto con el código 'REP-001'"));
        verify(repuestoRepository, never()).save(any(Repuesto.class));
    }

    @Test
    @DisplayName("Crear repuesto con costo unitario menor o igual a cero lanza ReglaNegocioException")
    void crearRepuestoCostoInvalidoLanzaExcepcion() {
        RepuestoForm formCero = new RepuestoForm(null, "REP-002", "Grasa", "GLN", BigDecimal.ZERO);
        when(repuestoRepository.existsByCodigo("REP-002")).thenReturn(false);

        ReglaNegocioException exCero = assertThrows(ReglaNegocioException.class, () -> repuestoService.crear(formCero));
        assertTrue(exCero.getMessage().contains("El costo unitario debe ser mayor a cero"));

        RepuestoForm formNegativo = new RepuestoForm(null, "REP-003", "Grasa", "GLN", new BigDecimal("-10.00"));
        when(repuestoRepository.existsByCodigo("REP-003")).thenReturn(false);

        ReglaNegocioException exNeg = assertThrows(ReglaNegocioException.class, () -> repuestoService.crear(formNegativo));
        assertTrue(exNeg.getMessage().contains("El costo unitario debe ser mayor a cero"));
        verify(repuestoRepository, never()).save(any(Repuesto.class));
    }

    @Test
    @DisplayName("Desactivación lógica de repuesto pone activo en false y nunca borra físicamente")
    void desactivarRepuestoLogico() {
        Repuesto repuesto = new Repuesto("REP-050", "Sensor", "UND", new BigDecimal("300.00"), true);
        repuesto.setId(50L);

        when(repuestoRepository.findById(50L)).thenReturn(Optional.of(repuesto));

        repuestoService.desactivar(50L);

        assertFalse(repuesto.isActivo());
        verify(repuestoRepository).save(repuesto);
        verify(repuestoRepository, never()).delete(any(Repuesto.class));
        verify(repuestoRepository, never()).deleteById(any());
    }

    @Test
    @DisplayName("Buscar repuesto no existente lanza RecursoNoEncontradoException")
    void buscarRepuestoNoExistenteLanzaExcepcion() {
        when(repuestoRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () -> repuestoService.obtenerPorId(999L));
    }
}
