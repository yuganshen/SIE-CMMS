package com.agroalert.sie.controlador;

import com.agroalert.sie.config.WebConfig;
import com.agroalert.sie.dto.DashboardDTO;
import com.agroalert.sie.dto.IndicadorEquipoDTO;
import com.agroalert.sie.excepcion.GlobalExceptionHandler;
import com.agroalert.sie.modelo.EstadoOrden;
import com.agroalert.sie.modelo.Rol;
import com.agroalert.sie.modelo.TipoMantenimiento;
import com.agroalert.sie.seguridad.AuthInterceptor;
import com.agroalert.sie.seguridad.SesionUsuario;
import com.agroalert.sie.servicio.EquipoService;
import com.agroalert.sie.servicio.IndicadorService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = {ReporteController.class, GlobalExceptionHandler.class})
@Import({WebConfig.class, AuthInterceptor.class})
class ReporteControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private IndicadorService indicadorService;

    @MockitoBean
    private EquipoService equipoService;

    private MockHttpSession supervisorSession() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(SesionUsuario.SESSION_KEY, new SesionUsuario(1L, "supervisor", "Supervisor", Rol.SUPERVISOR));
        return session;
    }

    @Test
    @DisplayName("GET /dashboard aplica filtro de periodo y tipo, muestra S/ y enlace CSV con fechaDesde/fechaHasta/tipo")
    void getDashboardConFiltrosYMonedaSoles() throws Exception {
        LocalDate desde = LocalDate.of(2026, 11, 1);
        LocalDate hasta = LocalDate.of(2026, 11, 30);

        DashboardDTO dto = new DashboardDTO();
        dto.setIndicadores(List.of(new IndicadorEquipoDTO(
                1L, "CAM-001", "Camión CAT",
                new BigDecimal("720"), new BigDecimal("10"), 1L,
                new BigDecimal("98.61"), new BigDecimal("5.00"), new BigDecimal("710.00"),
                new BigDecimal("1250.50")
        )));
        Map<EstadoOrden, Long> conteo = new EnumMap<>(EstadoOrden.class);
        for (EstadoOrden e : EstadoOrden.values()) conteo.put(e, 0L);
        conteo.put(EstadoOrden.CERRADA, 1L);
        dto.setConteoPorEstado(conteo);
        dto.setEquiposMasFallas(dto.getIndicadores());
        Map<YearMonth, BigDecimal> costos = new LinkedHashMap<>();
        costos.put(YearMonth.of(2026, 11), new BigDecimal("1250.50"));
        dto.setCostosPorMes(costos);
        dto.setOrdenesVencidas(List.of());

        when(indicadorService.construirDashboard(desde, hasta, TipoMantenimiento.CORRECTIVO)).thenReturn(dto);

        mockMvc.perform(get("/dashboard")
                        .session(supervisorSession())
                        .param("periodo", "2026-11")
                        .param("tipo", "CORRECTIVO"))
                .andExpect(status().isOk())
                .andExpect(view().name("reportes/dashboard"))
                .andExpect(model().attribute("periodoSeleccionado", "2026-11"))
                .andExpect(model().attribute("tipoSeleccionado", TipoMantenimiento.CORRECTIVO))
                .andExpect(content().string(containsString("onchange=\"this.form.submit()\"")))
                .andExpect(content().string(containsString("fechaDesde=2026-11-01")))
                .andExpect(content().string(containsString("fechaHasta=2026-11-30")))
                .andExpect(content().string(containsString("tipo=CORRECTIVO")))
                .andExpect(content().string(containsString("S/")))
                .andExpect(content().string(not(containsString("US$"))));

        verify(indicadorService).construirDashboard(desde, hasta, TipoMantenimiento.CORRECTIVO);
    }
}
