package com.agroalert.sie.servicio;

import com.agroalert.sie.dto.EquipoForm;
import com.agroalert.sie.excepcion.RecursoNoEncontradoException;
import com.agroalert.sie.excepcion.ReglaNegocioException;
import com.agroalert.sie.modelo.*;
import com.agroalert.sie.repositorio.EquipoRepository;
import com.agroalert.sie.repositorio.OrdenTrabajoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EquipoServiceTest {

    @Mock
    private EquipoRepository equipoRepository;

    @Mock
    private OrdenTrabajoRepository ordenTrabajoRepository;

    private EquipoService equipoService;

    @BeforeEach
    void setUp() {
        equipoService = new EquipoService(equipoRepository, ordenTrabajoRepository);
    }

    @Test
    @DisplayName("Listar y filtrar equipos activos delega correctamente al repositorio mediante Specification")
    void listarEquiposFiltrar() {
        List<Equipo> listaMock = List.of(
                new Equipo("CAM-001", "Camión CAT", TipoEquipo.CAMION, "Tajo Cerro Verde", Criticidad.ALTA, EstadoEquipo.OPERATIVO, BigDecimal.valueOf(1000), true, LocalDateTime.now())
        );
        when(equipoRepository.findAll(ArgumentMatchers.<Specification<Equipo>>any()))
                .thenReturn(listaMock);

        List<Equipo> resultado = equipoService.listarEquipos(TipoEquipo.CAMION, "Tajo Cerro Verde", Criticidad.ALTA, EstadoEquipo.OPERATIVO);

        assertNotNull(resultado);
        assertEquals(1, resultado.size());
        assertEquals("CAM-001", resultado.get(0).getCodigo());
        verify(equipoRepository).findAll(ArgumentMatchers.<Specification<Equipo>>any());
    }

    @Test
    @DisplayName("Listar equipos con filtros nulos o vacíos usa Specification sin fallar")
    void listarEquiposFiltrosVacios() {
        when(equipoRepository.findAll(ArgumentMatchers.<Specification<Equipo>>any()))
                .thenReturn(List.of());

        List<Equipo> resultado = equipoService.listarEquipos(null, "   ", null, null);

        assertNotNull(resultado);
        assertTrue(resultado.isEmpty());
        verify(equipoRepository).findAll(ArgumentMatchers.<Specification<Equipo>>any());
    }

    @Test
    @DisplayName("Crear equipo con datos válidos guarda exitosamente con activo=true")
    void crearEquipoExitoso() {
        EquipoForm form = new EquipoForm(null, "CAM-010", "Camión CAT 797F", TipoEquipo.CAMION, "Tajo", Criticidad.ALTA, EstadoEquipo.OPERATIVO, new BigDecimal("150.00"));

        when(equipoRepository.existsByCodigo("CAM-010")).thenReturn(false);
        when(equipoRepository.save(any(Equipo.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Equipo creado = equipoService.crear(form);

        assertNotNull(creado);
        assertEquals("CAM-010", creado.getCodigo());
        assertEquals("Camión CAT 797F", creado.getNombre());
        assertTrue(creado.isActivo());
        assertEquals(new BigDecimal("150.00"), creado.getHorasUso());
        verify(equipoRepository).save(any(Equipo.class));
    }

    @Test
    @DisplayName("Crear equipo con código duplicado lanza ReglaNegocioException")
    void crearEquipoCodigoDuplicadoLanzaExcepcion() {
        EquipoForm form = new EquipoForm(null, "CAM-001", "Camión Duplicado", TipoEquipo.CAMION, "Tajo", Criticidad.ALTA, EstadoEquipo.OPERATIVO, BigDecimal.ZERO);

        when(equipoRepository.existsByCodigo("CAM-001")).thenReturn(true);

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class, () -> equipoService.crear(form));

        assertTrue(ex.getMessage().contains("Ya existe un equipo con el código 'CAM-001'"));
        verify(equipoRepository, never()).save(any(Equipo.class));
    }

    @Test
    @DisplayName("Crear equipo con horas de uso negativas lanza ReglaNegocioException")
    void crearEquipoHorasNegativasLanzaExcepcion() {
        EquipoForm form = new EquipoForm(null, "CAM-099", "Camión Inválido", TipoEquipo.CAMION, "Tajo", Criticidad.ALTA, EstadoEquipo.OPERATIVO, new BigDecimal("-5.00"));

        when(equipoRepository.existsByCodigo("CAM-099")).thenReturn(false);

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class, () -> equipoService.crear(form));

        assertTrue(ex.getMessage().contains("Las horas de uso deben ser mayores o iguales a cero"));
        verify(equipoRepository, never()).save(any(Equipo.class));
    }

    @Test
    @DisplayName("Actualizar horas de uso exitosamente cuando el nuevo valor es mayor o igual")
    void actualizarHorasUsoExitoso() {
        Equipo equipo = new Equipo("PAL-001", "Pala 01", TipoEquipo.PALA, "Tajo", Criticidad.ALTA, EstadoEquipo.OPERATIVO, new BigDecimal("2000.00"), true, LocalDateTime.now());
        equipo.setId(10L);

        when(equipoRepository.findById(10L)).thenReturn(Optional.of(equipo));
        when(equipoRepository.save(any(Equipo.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Equipo actualizado = equipoService.actualizarHorasUso(10L, new BigDecimal("2050.50"));

        assertEquals(new BigDecimal("2050.50"), actualizado.getHorasUso());
        verify(equipoRepository).save(equipo);
    }

    @Test
    @DisplayName("Actualizar horas de uso con valor menor al actual lanza ReglaNegocioException")
    void actualizarHorasUsoMenorAlActualLanzaExcepcion() {
        Equipo equipo = new Equipo("PAL-001", "Pala 01", TipoEquipo.PALA, "Tajo", Criticidad.ALTA, EstadoEquipo.OPERATIVO, new BigDecimal("2000.00"), true, LocalDateTime.now());
        equipo.setId(10L);

        when(equipoRepository.findById(10L)).thenReturn(Optional.of(equipo));

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class, () ->
                equipoService.actualizarHorasUso(10L, new BigDecimal("1999.00"))
        );

        assertTrue(ex.getMessage().contains("no pueden ser menores a las horas actuales"));
        verify(equipoRepository, never()).save(any(Equipo.class));
    }

    @Test
    @DisplayName("Actualizar horas de uso con valor negativo lanza ReglaNegocioException")
    void actualizarHorasUsoNegativasLanzaExcepcion() {
        Equipo equipo = new Equipo("PAL-001", "Pala 01", TipoEquipo.PALA, "Tajo", Criticidad.ALTA, EstadoEquipo.OPERATIVO, new BigDecimal("2000.00"), true, LocalDateTime.now());
        equipo.setId(10L);

        when(equipoRepository.findById(10L)).thenReturn(Optional.of(equipo));

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class, () ->
                equipoService.actualizarHorasUso(10L, new BigDecimal("-10.00"))
        );

        assertTrue(ex.getMessage().contains("Las horas de uso deben ser mayores o iguales a cero"));
        verify(equipoRepository, never()).save(any(Equipo.class));
    }

    @Test
    @DisplayName("Desactivación lógica cambia activo a false y nunca borra físicamente")
    void desactivarLogicoExitoso() {
        Equipo equipo = new Equipo("MOL-001", "Molino 01", TipoEquipo.MOLINO, "Concentradora", Criticidad.ALTA, EstadoEquipo.OPERATIVO, new BigDecimal("5000.00"), true, LocalDateTime.now());
        equipo.setId(5L);

        when(equipoRepository.findById(5L)).thenReturn(Optional.of(equipo));

        equipoService.desactivar(5L);

        assertFalse(equipo.isActivo());
        verify(equipoRepository).save(equipo);
        verify(equipoRepository, never()).delete(any(Equipo.class));
        verify(equipoRepository, never()).deleteById(any());
    }

    @Test
    @DisplayName("Buscar equipo no existente lanza RecursoNoEncontradoException")
    void buscarEquipoNoExistenteLanzaExcepcion() {
        when(equipoRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () -> equipoService.obtenerPorId(999L));
    }

    @Test
    @DisplayName("Consultar historial de órdenes de trabajo de un equipo")
    void consultarHistorialOrdenes() {
        Equipo equipo = new Equipo("CAM-001", "Camión CAT", TipoEquipo.CAMION, "Tajo", Criticidad.ALTA, EstadoEquipo.OPERATIVO, BigDecimal.ZERO, true, LocalDateTime.now());
        equipo.setId(1L);

        when(equipoRepository.findById(1L)).thenReturn(Optional.of(equipo));
        when(ordenTrabajoRepository.findByEquipoIdOrderByFechaProgramadaDesc(1L)).thenReturn(List.of());

        List<OrdenTrabajo> historial = equipoService.obtenerHistorialOrdenes(1L);

        assertNotNull(historial);
        verify(ordenTrabajoRepository).findByEquipoIdOrderByFechaProgramadaDesc(1L);
    }
}
