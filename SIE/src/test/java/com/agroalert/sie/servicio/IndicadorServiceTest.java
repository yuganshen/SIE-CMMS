package com.agroalert.sie.servicio;

import com.agroalert.sie.dto.IndicadorEquipoDTO;
import com.agroalert.sie.modelo.*;
import com.agroalert.sie.repositorio.EquipoRepository;
import com.agroalert.sie.repositorio.OrdenTrabajoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IndicadorServiceTest {
    @Mock OrdenTrabajoRepository ordenRepository;
    @Mock EquipoRepository equipoRepository;

    @Test void calculaDisponibilidadMttrYMtbfConFallas() {
        Equipo equipo = new Equipo(); equipo.setId(1L); equipo.setCodigo("CAM-001"); equipo.setNombre("Camión 1");
        OrdenTrabajo c1 = cerrada(equipo, TipoMantenimiento.CORRECTIVO, "10.00", "5.00", "100.00");
        OrdenTrabajo c2 = cerrada(equipo, TipoMantenimiento.CORRECTIVO, "14.00", "3.00", "150.00");
        when(ordenRepository.findCerradasEnPeriodo(any(), any())).thenReturn(List.of(c1, c2));

        List<IndicadorEquipoDTO> datos = new IndicadorService(ordenRepository, equipoRepository)
                .calcularIndicadores(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 31), null);

        IndicadorEquipoDTO d = datos.get(0);
        assertEquals(0, d.getHorasParada().compareTo(new BigDecimal("8.00")));
        assertEquals(0, d.getMttr().compareTo(new BigDecimal("12.00")));
        assertEquals(0, d.getMtbf().compareTo(new BigDecimal("368.00")));
        assertEquals(new BigDecimal("98.92"), d.getDisponibilidadPorcentaje());
        assertEquals(0, d.getCostoAcumulado().compareTo(new BigDecimal("250.00")));
    }

    @Test void mtbfEsNuloSinFallasSinAritmetica() {
        Equipo equipo = new Equipo(); equipo.setId(2L); equipo.setCodigo("BOM-001"); equipo.setNombre("Bomba 1");
        OrdenTrabajo preventiva = cerrada(equipo, TipoMantenimiento.PREVENTIVO, "4.00", "2.00", "50.00");
        when(ordenRepository.findCerradasEnPeriodo(any(), any())).thenReturn(List.of(preventiva));

        IndicadorEquipoDTO d = new IndicadorService(ordenRepository, equipoRepository)
                .calcularIndicadores(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 31), null).get(0);
        assertNull(d.getMtbf());
        assertNull(d.getMttr());
        assertEquals(0, d.getCantidadCorrectivas());
    }

    private OrdenTrabajo cerrada(Equipo equipo, TipoMantenimiento tipo, String trabajadas, String parada, String costo) {
        OrdenTrabajo o = new OrdenTrabajo(); o.setEquipo(equipo); o.setTipo(tipo); o.setEstado(EstadoOrden.CERRADA);
        o.setHorasTrabajadas(new BigDecimal(trabajadas)); o.setHorasParada(new BigDecimal(parada)); o.setCostoTotal(new BigDecimal(costo));
        o.setFechaCierre(LocalDate.of(2026, 1, 15).atStartOfDay()); o.setFechaProgramada(LocalDate.of(2026, 1, 15));
        return o;
    }
}
