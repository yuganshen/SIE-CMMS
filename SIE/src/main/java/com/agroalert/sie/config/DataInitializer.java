package com.agroalert.sie.config;

import com.agroalert.sie.modelo.*;
import com.agroalert.sie.repositorio.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
@Profile({"dev", "prod"})
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final UsuarioRepository usuarioRepository;
    private final EquipoRepository equipoRepository;
    private final RepuestoRepository repuestoRepository;
    private final OrdenTrabajoRepository ordenTrabajoRepository;
    private final OrdenRepuestoRepository ordenRepuestoRepository;
    private final HistorialEstadoOrdenRepository historialRepository;
    private final PlanPreventivoRepository planPreventivoRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(UsuarioRepository usuarioRepository,
                           EquipoRepository equipoRepository,
                           RepuestoRepository repuestoRepository,
                           OrdenTrabajoRepository ordenTrabajoRepository,
                           OrdenRepuestoRepository ordenRepuestoRepository,
                           HistorialEstadoOrdenRepository historialRepository,
                           PlanPreventivoRepository planPreventivoRepository,
                           PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.equipoRepository = equipoRepository;
        this.repuestoRepository = repuestoRepository;
        this.ordenTrabajoRepository = ordenTrabajoRepository;
        this.ordenRepuestoRepository = ordenRepuestoRepository;
        this.historialRepository = historialRepository;
        this.planPreventivoRepository = planPreventivoRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        if (usuarioRepository.count() > 0) return;

        inicializarUsuarios();
        inicializarEquipos();
        inicializarRepuestos();
        inicializarOrdenesTrabajo();
        inicializarPlanesPreventivos();
    }

    private void inicializarUsuarios() {
        if (usuarioRepository.count() == 0) {
            log.info("Inicializando usuarios de demostración en entorno dev...");
            LocalDateTime ahora = LocalDateTime.now();
            String defaultPasswordHash = passwordEncoder.encode("123456");

            Usuario planner = new Usuario(
                    "planner",
                    "Planificador de Mantenimiento",
                    defaultPasswordHash,
                    Rol.PLANNER,
                    true,
                    ahora
            );

            Usuario supervisor = new Usuario(
                    "supervisor",
                    "Supervisor de Operaciones",
                    defaultPasswordHash,
                    Rol.SUPERVISOR,
                    true,
                    ahora
            );

            Usuario tecnico1 = new Usuario(
                    "tecnico1",
                    "Técnico Mecánico 1",
                    defaultPasswordHash,
                    Rol.TECNICO,
                    true,
                    ahora
            );

            Usuario tecnico2 = new Usuario(
                    "tecnico2",
                    "Técnico Electricista 2",
                    defaultPasswordHash,
                    Rol.TECNICO,
                    true,
                    ahora
            );

            Usuario sistema = new Usuario(
                    "sistema",
                    "Sistema Automatizado",
                    passwordEncoder.encode(UUID.randomUUID().toString()),
                    Rol.SUPERVISOR,
                    false,
                    ahora
            );

            usuarioRepository.saveAll(List.of(planner, supervisor, tecnico1, tecnico2, sistema));
            log.info("Usuarios de demostración creados exitosamente (planner, supervisor, tecnico1, tecnico2, sistema).");
        }
    }

    private void inicializarEquipos() {
        if (equipoRepository.count() == 0) {
            log.info("Inicializando equipos de demostración (Operación Minera Cerro Verde)...");
            LocalDateTime ahora = LocalDateTime.now();
            List<Equipo> equipos = new ArrayList<>();

            // 8 Camiones Mineros de Acarreo (CAM-001 a CAM-008)
            equipos.add(new Equipo("CAM-001", "Camión Minero Caterpillar 797F #01", TipoEquipo.CAMION, "Tajo Cerro Verde", Criticidad.ALTA, EstadoEquipo.OPERATIVO, new BigDecimal("14250.00"), true, ahora.minusMonths(18)));
            equipos.add(new Equipo("CAM-002", "Camión Minero Caterpillar 797F #02", TipoEquipo.CAMION, "Tajo Cerro Verde", Criticidad.ALTA, EstadoEquipo.OPERATIVO, new BigDecimal("12800.50"), true, ahora.minusMonths(16)));
            equipos.add(new Equipo("CAM-003", "Camión Minero Caterpillar 797F #03", TipoEquipo.CAMION, "Tajo Cerro Verde", Criticidad.ALTA, EstadoEquipo.EN_MANTENIMIENTO, new BigDecimal("16120.00"), true, ahora.minusMonths(20)));
            equipos.add(new Equipo("CAM-004", "Camión Minero Caterpillar 797F #04", TipoEquipo.CAMION, "Tajo Santa Rosa", Criticidad.ALTA, EstadoEquipo.OPERATIVO, new BigDecimal("9850.25"), true, ahora.minusMonths(12)));
            equipos.add(new Equipo("CAM-005", "Camión Minero Komatsu 930E-4 #05", TipoEquipo.CAMION, "Tajo Santa Rosa", Criticidad.ALTA, EstadoEquipo.OPERATIVO, new BigDecimal("18400.00"), true, ahora.minusMonths(24)));
            equipos.add(new Equipo("CAM-006", "Camión Minero Komatsu 930E-4 #06", TipoEquipo.CAMION, "Tajo Santa Rosa", Criticidad.ALTA, EstadoEquipo.OPERATIVO, new BigDecimal("7320.00"), true, ahora.minusMonths(9)));
            equipos.add(new Equipo("CAM-007", "Camión Minero Komatsu 930E-4 #07", TipoEquipo.CAMION, "Tajo Cerro Verde", Criticidad.ALTA, EstadoEquipo.FUERA_DE_SERVICIO, new BigDecimal("22100.00"), true, ahora.minusMonths(30)));
            equipos.add(new Equipo("CAM-008", "Camión Minero Komatsu 930E-4 #08", TipoEquipo.CAMION, "Tajo Santa Rosa", Criticidad.MEDIA, EstadoEquipo.OPERATIVO, new BigDecimal("4500.75"), true, ahora.minusMonths(6)));

            // 4 Palas Eléctricas / Hidráulicas (PAL-001 a PAL-004)
            equipos.add(new Equipo("PAL-001", "Pala Eléctrica Bucyrus 495HR #01", TipoEquipo.PALA, "Tajo Cerro Verde", Criticidad.ALTA, EstadoEquipo.OPERATIVO, new BigDecimal("24500.00"), true, ahora.minusMonths(36)));
            equipos.add(new Equipo("PAL-002", "Pala Eléctrica P&H 4100XPC #02", TipoEquipo.PALA, "Tajo Cerro Verde", Criticidad.ALTA, EstadoEquipo.OPERATIVO, new BigDecimal("19800.00"), true, ahora.minusMonths(28)));
            equipos.add(new Equipo("PAL-003", "Pala Hidráulica CAT 6060 #03", TipoEquipo.PALA, "Tajo Santa Rosa", Criticidad.ALTA, EstadoEquipo.EN_MANTENIMIENTO, new BigDecimal("11200.00"), true, ahora.minusMonths(15)));
            equipos.add(new Equipo("PAL-004", "Pala Eléctrica P&H 4100XPC #04", TipoEquipo.PALA, "Tajo Santa Rosa", Criticidad.ALTA, EstadoEquipo.OPERATIVO, new BigDecimal("15600.50"), true, ahora.minusMonths(22)));

            // 3 Chancadoras Primarias / Secundarias (CHA-001 a CHA-003)
            equipos.add(new Equipo("CHA-001", "Chancadora Giratoria Fuller-Traylor 60x89 #01", TipoEquipo.CHANCADORA, "Chancado Primario C1", Criticidad.ALTA, EstadoEquipo.OPERATIVO, new BigDecimal("28400.00"), true, ahora.minusMonths(40)));
            equipos.add(new Equipo("CHA-002", "Chancadora Giratoria Fuller-Traylor 60x89 #02", TipoEquipo.CHANCADORA, "Chancado Primario C2", Criticidad.ALTA, EstadoEquipo.OPERATIVO, new BigDecimal("17900.00"), true, ahora.minusMonths(26)));
            equipos.add(new Equipo("CHA-003", "Chancadora de Cono Metso MP1000", TipoEquipo.CHANCADORA, "Chancado Secundario C1", Criticidad.MEDIA, EstadoEquipo.OPERATIVO, new BigDecimal("13450.00"), true, ahora.minusMonths(19)));

            // 4 Molinos SAG y de Bolas (MOL-001 a MOL-004)
            equipos.add(new Equipo("MOL-001", "Molino SAG 40ft C1", TipoEquipo.MOLINO, "Concentradora C1", Criticidad.ALTA, EstadoEquipo.OPERATIVO, new BigDecimal("26800.00"), true, ahora.minusMonths(38)));
            equipos.add(new Equipo("MOL-002", "Molino de Bolas 26ft C1-A", TipoEquipo.MOLINO, "Concentradora C1", Criticidad.ALTA, EstadoEquipo.OPERATIVO, new BigDecimal("25100.00"), true, ahora.minusMonths(35)));
            equipos.add(new Equipo("MOL-003", "Molino SAG 40ft C2", TipoEquipo.MOLINO, "Concentradora C2", Criticidad.ALTA, EstadoEquipo.OPERATIVO, new BigDecimal("16500.00"), true, ahora.minusMonths(24)));
            equipos.add(new Equipo("MOL-004", "Molino de Bolas 26ft C2-B", TipoEquipo.MOLINO, "Concentradora C2", Criticidad.ALTA, EstadoEquipo.EN_MANTENIMIENTO, new BigDecimal("14900.00"), true, ahora.minusMonths(21)));

            // 6 Bombas de Pulpa y Soluciones (BOM-001 a BOM-006)
            equipos.add(new Equipo("BOM-001", "Bomba de Pulpa Warman 20/18 C1", TipoEquipo.BOMBA, "Concentradora C1", Criticidad.ALTA, EstadoEquipo.OPERATIVO, new BigDecimal("8600.00"), true, ahora.minusMonths(12)));
            equipos.add(new Equipo("BOM-002", "Bomba de Pulpa Warman 20/18 C2", TipoEquipo.BOMBA, "Concentradora C2", Criticidad.ALTA, EstadoEquipo.OPERATIVO, new BigDecimal("6200.00"), true, ahora.minusMonths(9)));
            equipos.add(new Equipo("BOM-003", "Bomba de Relaves GIW Minerals #01", TipoEquipo.BOMBA, "Presa de Relaves Linga", Criticidad.ALTA, EstadoEquipo.OPERATIVO, new BigDecimal("11400.00"), true, ahora.minusMonths(18)));
            equipos.add(new Equipo("BOM-004", "Bomba de Relaves GIW Minerals #02", TipoEquipo.BOMBA, "Presa de Relaves Linga", Criticidad.ALTA, EstadoEquipo.FUERA_DE_SERVICIO, new BigDecimal("13100.00"), true, ahora.minusMonths(20)));
            equipos.add(new Equipo("BOM-005", "Bomba de Solución Rica ILS Sulzer", TipoEquipo.BOMBA, "Planta SX/EW", Criticidad.MEDIA, EstadoEquipo.OPERATIVO, new BigDecimal("5400.00"), true, ahora.minusMonths(8)));
            equipos.add(new Equipo("BOM-006", "Bomba Centrífuga de Agua de Proceso Goulds", TipoEquipo.BOMBA, "Planta SX/EW", Criticidad.BAJA, EstadoEquipo.OPERATIVO, new BigDecimal("3200.00"), true, ahora.minusMonths(5)));

            equipoRepository.saveAll(equipos);
            log.info("25 Equipos mineros de demostración creados exitosamente.");
        }
    }

    private void inicializarRepuestos() {
        if (repuestoRepository.count() == 0) {
            log.info("Inicializando catálogo de repuestos mineros de demostración...");
            List<Repuesto> repuestos = new ArrayList<>();

            // Filtros (5)
            repuestos.add(new Repuesto("REP-FLT-001", "Filtro de Aceite de Motor CAT 1R-1808", "UND", new BigDecimal("48.50"), true));
            repuestos.add(new Repuesto("REP-FLT-002", "Filtro Hidráulico de Alta Presión Parker 10-Micrón", "UND", new BigDecimal("135.00"), true));
            repuestos.add(new Repuesto("REP-FLT-003", "Filtro de Aire Primario Radial Seal Donaldson", "UND", new BigDecimal("89.90"), true));
            repuestos.add(new Repuesto("REP-FLT-004", "Filtro Separador de Agua Combustible Racor", "UND", new BigDecimal("62.50"), true));
            repuestos.add(new Repuesto("REP-FLT-005", "Filtro de Transmisión Allison Transynd", "UND", new BigDecimal("118.00"), true));

            // Neumáticos y Rodado (5)
            repuestos.add(new Repuesto("REP-ROD-001", "Neumático Gigante 59/80R63 Michelin XDR2", "UND", new BigDecimal("42500.00"), true));
            repuestos.add(new Repuesto("REP-ROD-002", "Juego de Zapatas de Oruga Forjadas Pala P&H", "JGO", new BigDecimal("18500.00"), true));
            repuestos.add(new Repuesto("REP-ROD-003", "Eslabón Maestro de Cadena de Oruga Bucyrus", "UND", new BigDecimal("1250.00"), true));
            repuestos.add(new Repuesto("REP-ROD-004", "Rodillo Superior de Soporte de Oruga", "UND", new BigDecimal("980.00"), true));
            repuestos.add(new Repuesto("REP-ROD-005", "Rueda Guía Frontal Tensora de Oruga", "UND", new BigDecimal("3600.00"), true));

            // Frenos y Suspensión (5)
            repuestos.add(new Repuesto("REP-FRN-001", "Kit de Pastillas de Freno Húmedo Komatsu 930E", "JGO", new BigDecimal("2150.00"), true));
            repuestos.add(new Repuesto("REP-FRN-002", "Disco de Freno Delantero CAT 797F", "UND", new BigDecimal("1950.00"), true));
            repuestos.add(new Repuesto("REP-FRN-003", "Caliper Hidráulico de Freno de Servicio MICO", "UND", new BigDecimal("3400.00"), true));
            repuestos.add(new Repuesto("REP-SUS-001", "Cilindro de Suspensión Delantera Strut CAT", "UND", new BigDecimal("14800.00"), true));
            repuestos.add(new Repuesto("REP-SUS-002", "Kit de Sellos para Suspensión Trasera", "JGO", new BigDecimal("680.00"), true));

            // Sistema Hidráulico (5)
            repuestos.add(new Repuesto("REP-HID-001", "Manguera Hidráulica 4-Espiral 1.5 pulg 5000 PSI", "MTR", new BigDecimal("75.00"), true));
            repuestos.add(new Repuesto("REP-HID-002", "Válvula de Control Direccional Proporcional Rexroth", "UND", new BigDecimal("4950.00"), true));
            repuestos.add(new Repuesto("REP-HID-003", "Bomba Principal de Pistones de Caudal Variable", "UND", new BigDecimal("8750.00"), true));
            repuestos.add(new Repuesto("REP-HID-004", "Kit de Sellos Hidráulicos Viton para Cilindro de Levante", "JGO", new BigDecimal("420.00"), true));
            repuestos.add(new Repuesto("REP-HID-005", "Acople Rápido Hidráulico de Alta Presión 1 pulg", "UND", new BigDecimal("165.00"), true));

            // Motor y Componentes Eléctricos (5)
            repuestos.add(new Repuesto("REP-MOT-001", "Inyector Electrónico Common Rail CAT C175", "UND", new BigDecimal("1450.00"), true));
            repuestos.add(new Repuesto("REP-MOT-002", "Turbocargador de Geometría Variable Garrett", "UND", new BigDecimal("7800.00"), true));
            repuestos.add(new Repuesto("REP-MOT-003", "Correa Poly-V de 8 Canales EPDM Heavy Duty", "UND", new BigDecimal("115.00"), true));
            repuestos.add(new Repuesto("REP-ELE-001", "Sensor de Presión y Temperatura de Aceite 4-20mA", "UND", new BigDecimal("285.00"), true));
            repuestos.add(new Repuesto("REP-ELE-002", "Alternador de Carga Pesada 24V 150A Delco Remy", "UND", new BigDecimal("920.00"), true));

            // Chancado y Molienda (5)
            repuestos.add(new Repuesto("REP-CHA-001", "Manto Revestimiento Manganeso Chancadora Fuller", "UND", new BigDecimal("16200.00"), true));
            repuestos.add(new Repuesto("REP-CHA-002", "Cóncavo Superior de Desgaste Chancado Primario", "UND", new BigDecimal("12800.00"), true));
            repuestos.add(new Repuesto("REP-MOL-001", "Liner de Acero Cromo-Molibdeno Molino SAG 40ft", "UND", new BigDecimal("8600.00"), true));
            repuestos.add(new Repuesto("REP-MOL-002", "Bola de Acero Forjado 3 pulg para Molino de Bolas", "KG", new BigDecimal("2.45"), true));
            repuestos.add(new Repuesto("REP-MOL-003", "Bola de Acero Forjado 5 pulg de Alta Densidad SAG", "KG", new BigDecimal("2.85"), true));

            // Bombas, Fajas y Lubricantes (5)
            repuestos.add(new Repuesto("REP-BOM-001", "Impulsor de Alto Desgaste Bomba Warman 20/18", "UND", new BigDecimal("6400.00"), true));
            repuestos.add(new Repuesto("REP-BOM-002", "Forro de Voluta en Caucho Natural Linatex", "UND", new BigDecimal("5200.00"), true));
            repuestos.add(new Repuesto("REP-BOM-003", "Sello Mecánico de Cartucho para Bomba de Pulpa", "JGO", new BigDecimal("4150.00"), true));
            repuestos.add(new Repuesto("REP-FAJ-001", "Faja Transportadora ST-4500 Cable Acero 72 pulg", "MTR", new BigDecimal("460.00"), true));
            repuestos.add(new Repuesto("REP-LUB-001", "Grasa Multipropósito Sintética Mobilith SHC 460", "GLN", new BigDecimal("88.00"), true));

            repuestoRepository.saveAll(repuestos);
            log.info("35 Repuestos mineros de demostración creados exitosamente.");
        }
    }

    private void inicializarPlanesPreventivos() {
        if (planPreventivoRepository.count() != 0) return;
        Map<String, Equipo> equipos = equipoRepository.findAll().stream()
                .collect(Collectors.toMap(Equipo::getCodigo, Function.identity()));
        LocalDate hoy = LocalDate.now();
        List<PlanPreventivo> planes = List.of(
                new PlanPreventivo(equipos.get("CAM-001"), "Cambio de aceite y filtros", TipoRegla.POR_DIAS, 30, Prioridad.ALTA, hoy, null, true),
                new PlanPreventivo(equipos.get("CAM-003"), "Inspección de frenos", TipoRegla.POR_DIAS, 15, Prioridad.MEDIA, hoy.minusDays(1), null, true),
                new PlanPreventivo(equipos.get("PAL-003"), "Servicio mayor de transmisión", TipoRegla.POR_HORAS, 500, Prioridad.ALTA, null, new BigDecimal("11200"), true),
                new PlanPreventivo(equipos.get("CHA-001"), "Revisión de manto y cóncavo", TipoRegla.POR_HORAS, 1000, Prioridad.ALTA, null, new BigDecimal("28450"), true),
                new PlanPreventivo(equipos.get("MOL-002"), "Lubricación de piñones", TipoRegla.POR_DIAS, 7, Prioridad.MEDIA, hoy.plusDays(3), null, true),
                new PlanPreventivo(equipos.get("BOM-001"), "Cambio de sello mecánico", TipoRegla.POR_HORAS, 250, Prioridad.ALTA, null, new BigDecimal("8820"), true),
                new PlanPreventivo(equipos.get("CAM-005"), "Rotación de neumáticos", TipoRegla.POR_DIAS, 45, Prioridad.BAJA, hoy.plusDays(8), null, true),
                new PlanPreventivo(equipos.get("BOM-004"), "Calibración de válvulas", TipoRegla.POR_HORAS, 300, Prioridad.MEDIA, null, new BigDecimal("13500"), true)
        );
        planPreventivoRepository.saveAll(planes);
        log.info("8 planes preventivos de demostración creados.");
    }

    private void inicializarOrdenesTrabajo() {
        if (ordenTrabajoRepository.count() == 0) {
            log.info("Inicializando órdenes de trabajo de demostración...");

            Map<String, Usuario> usuarios = usuarioRepository.findAll().stream()
                    .collect(Collectors.toMap(Usuario::getUsername, Function.identity()));
            Map<String, Equipo> equipos = equipoRepository.findAll().stream()
                    .collect(Collectors.toMap(Equipo::getCodigo, Function.identity()));
            Map<String, Repuesto> repuestos = repuestoRepository.findAll().stream()
                    .collect(Collectors.toMap(Repuesto::getCodigo, Function.identity()));

            Usuario planner = usuarios.get("planner");
            Usuario supervisor = usuarios.get("supervisor");
            Usuario tecnico1 = usuarios.get("tecnico1");
            Usuario tecnico2 = usuarios.get("tecnico2");
            Usuario sistema = usuarios.get("sistema");

            LocalDate hoy = LocalDate.now();
            LocalDateTime ahora = LocalDateTime.now();
            BigDecimal tarifa = new BigDecimal("45.00");

            // 1. CERRADA - Correctiva: CAM-001 (hace ~75 días)
            crearOrdenCompleta("OT-2026-0001", equipos.get("CAM-001"), TipoMantenimiento.CORRECTIVO, Prioridad.ALTA,
                    "Falla en sistema de frenos delanteros con fuga hidráulica severa.",
                    EstadoOrden.CERRADA, hoy.minusDays(75), ahora.minusDays(76), planner, tecnico1,
                    ahora.minusDays(75), ahora.minusDays(75).plusHours(12),
                    new BigDecimal("12.00"), new BigDecimal("14.50"), tarifa, supervisor, ahora.minusDays(75).plusHours(14),
                    "Reemplazo de discos y cambio de filtros completado. Prueba de frenado satisfactoria.", null,
                    List.of(
                            new ConsumoRepuestoDTO(repuestos.get("REP-FLT-001"), new BigDecimal("4.00")),
                            new ConsumoRepuestoDTO(repuestos.get("REP-FRN-002"), new BigDecimal("2.00"))
                    ));

            // 2. CERRADA - Correctiva: PAL-001 (hace ~60 días)
            crearOrdenCompleta("OT-2026-0002", equipos.get("PAL-001"), TipoMantenimiento.CORRECTIVO, Prioridad.ALTA,
                    "Rotura de mangueras de levante principal y daño en eslabón de oruga.",
                    EstadoOrden.CERRADA, hoy.minusDays(60), ahora.minusDays(61), planner, tecnico2,
                    ahora.minusDays(60), ahora.minusDays(60).plusHours(25),
                    new BigDecimal("25.00"), new BigDecimal("30.00"), tarifa, supervisor, ahora.minusDays(59),
                    "Reparación de circuito hidráulico y ensamble de eslabón maestro.", null,
                    List.of(
                            new ConsumoRepuestoDTO(repuestos.get("REP-ROD-003"), new BigDecimal("2.00")),
                            new ConsumoRepuestoDTO(repuestos.get("REP-HID-001"), new BigDecimal("10.00"))
                    ));

            // 3. CERRADA - Preventiva: CHA-001 (hace ~45 días)
            crearOrdenCompleta("OT-2026-0003", equipos.get("CHA-001"), TipoMantenimiento.PREVENTIVO, Prioridad.MEDIA,
                    "Engrase y lubricación general de componentes de chancado primario.",
                    EstadoOrden.CERRADA, hoy.minusDays(45), null, sistema, tecnico1,
                    ahora.minusDays(45), ahora.minusDays(45).plusHours(8),
                    new BigDecimal("8.00"), new BigDecimal("8.00"), tarifa, supervisor, ahora.minusDays(45).plusHours(10),
                    "Lubricación ejecutada bajo pauta preventiva semestral.", null,
                    List.of(
                            new ConsumoRepuestoDTO(repuestos.get("REP-LUB-001"), new BigDecimal("5.00"))
                    ));

            // 4. CERRADA - Correctiva: MOL-001 (hace ~35 días)
            crearOrdenCompleta("OT-2026-0004", equipos.get("MOL-001"), TipoMantenimiento.CORRECTIVO, Prioridad.ALTA,
                    "Desgaste prematuro de bolas y desbalanceo en corona de giro.",
                    EstadoOrden.CERRADA, hoy.minusDays(35), ahora.minusDays(36), planner, tecnico2,
                    ahora.minusDays(35), ahora.minusDays(35).plusHours(16),
                    new BigDecimal("16.00"), new BigDecimal("18.00"), tarifa, supervisor, ahora.minusDays(34),
                    "Recarga de medios de molienda y ajuste de torque.", null,
                    List.of(
                            new ConsumoRepuestoDTO(repuestos.get("REP-MOL-002"), new BigDecimal("500.00"))
                    ));

            // 5. CERRADA - Correctiva: BOM-001 (hace ~20 días)
            crearOrdenCompleta("OT-2026-0005", equipos.get("BOM-001"), TipoMantenimiento.CORRECTIVO, Prioridad.ALTA,
                    "Fuga de pulpa por falla en sello mecánico de cartucho.",
                    EstadoOrden.CERRADA, hoy.minusDays(20), ahora.minusDays(21), planner, tecnico1,
                    ahora.minusDays(20), ahora.minusDays(20).plusHours(6),
                    new BigDecimal("6.00"), new BigDecimal("7.00"), tarifa, supervisor, ahora.minusDays(20).plusHours(8),
                    "Reemplazo de sello mecánico e inspección de camisa de eje.", null,
                    List.of(
                            new ConsumoRepuestoDTO(repuestos.get("REP-BOM-003"), new BigDecimal("1.00"))
                    ));

            // 6. CERRADA - Preventiva: CAM-002 (hace ~15 días)
            crearOrdenCompleta("OT-2026-0006", equipos.get("CAM-002"), TipoMantenimiento.PREVENTIVO, Prioridad.MEDIA,
                    "Mantenimiento preventivo PM1: cambio de filtros de aire y combustible.",
                    EstadoOrden.CERRADA, hoy.minusDays(15), null, sistema, tecnico2,
                    ahora.minusDays(15), ahora.minusDays(15).plusHours(4),
                    new BigDecimal("4.00"), new BigDecimal("4.00"), tarifa, supervisor, ahora.minusDays(15).plusHours(6),
                    "Filtros reemplazados y niveles verificados correctamente.", null,
                    List.of(
                            new ConsumoRepuestoDTO(repuestos.get("REP-FLT-003"), new BigDecimal("2.00")),
                            new ConsumoRepuestoDTO(repuestos.get("REP-FLT-004"), new BigDecimal("2.00"))
                    ));

            // 7. RECHAZADA - CAM-004 (hace ~30 días)
            crearOrdenRechazada("OT-2026-0007", equipos.get("CAM-004"), TipoMantenimiento.CORRECTIVO, Prioridad.BAJA,
                    "Solicitud de cambio cosmético en cabina de operador y molduras.",
                    hoy.minusDays(30), ahora.minusDays(31), planner, supervisor,
                    "Rechazado: no procede cambio estético en período de parada operativa mayor.");

            // 8. RECHAZADA - BOM-002 (hace ~12 días)
            crearOrdenRechazada("OT-2026-0008", equipos.get("BOM-002"), TipoMantenimiento.CORRECTIVO, Prioridad.MEDIA,
                    "Inspección no programada de impulsor.",
                    hoy.minusDays(12), ahora.minusDays(13), planner, supervisor,
                    "Rechazado: equipo ya asignado en parada de planta general.");

            // 9. EJECUTADA - CAM-005 (hace 4 días)
            crearOrdenEjecutada("OT-2026-0009", equipos.get("CAM-005"), TipoMantenimiento.CORRECTIVO, Prioridad.ALTA,
                    "Cambio de inyectores por pérdida de potencia en rampa de subida.",
                    hoy.minusDays(4), ahora.minusDays(5), planner, tecnico1, ahora.minusDays(4),
                    new BigDecimal("10.00"), new BigDecimal("12.00"), tarifa,
                    "Inyectores reemplazados y calibrados. Pendiente validación de supervisor para cierre.",
                    List.of(new ConsumoRepuestoDTO(repuestos.get("REP-MOT-001"), new BigDecimal("2.00"))));

            // 10. EJECUTADA - PAL-002 (hace 2 días)
            crearOrdenEjecutada("OT-2026-0010", equipos.get("PAL-002"), TipoMantenimiento.CORRECTIVO, Prioridad.ALTA,
                    "Sustitución de válvula direccional proporcional de giro.",
                    hoy.minusDays(2), ahora.minusDays(3), planner, tecnico2, ahora.minusDays(2),
                    new BigDecimal("14.00"), new BigDecimal("15.00"), tarifa,
                    "Instalación de válvula Rexroth culminada con pruebas de presión normales.",
                    List.of(new ConsumoRepuestoDTO(repuestos.get("REP-HID-002"), new BigDecimal("1.00"))));

            // 11. EN_EJECUCION - CAM-003 (iniciada ayer)
            crearOrdenEnEjecucion("OT-2026-0011", equipos.get("CAM-003"), TipoMantenimiento.CORRECTIVO, Prioridad.ALTA,
                    "Reparación del circuito de alta presión hidráulica.",
                    hoy.minusDays(1), ahora.minusDays(2), planner, tecnico1, ahora.minusDays(1), tarifa,
                    List.of(new ConsumoRepuestoDTO(repuestos.get("REP-FLT-002"), new BigDecimal("1.00"))));

            // 12. EN_EJECUCION - PAL-003 (iniciada hoy)
            crearOrdenEnEjecucion("OT-2026-0012", equipos.get("PAL-003"), TipoMantenimiento.CORRECTIVO, Prioridad.ALTA,
                    "Cambio de rodillos superiores de oruga por desgaste severo.",
                    hoy, ahora.minusHours(4), planner, tecnico2, ahora.minusHours(2), tarifa,
                    List.of(new ConsumoRepuestoDTO(repuestos.get("REP-ROD-004"), new BigDecimal("2.00"))));

            // 13. APROBADA con técnico asignado - MOL-004 (programada para dentro de 3 días)
            crearOrdenAprobada("OT-2026-0013", equipos.get("MOL-004"), TipoMantenimiento.PREVENTIVO, Prioridad.ALTA,
                    "Inspección de liners de molino y ajuste de pernos.",
                    hoy.plusDays(3), planner, supervisor, tecnico1);

            // 14. APROBADA sin técnico asignado - BOM-003 (programada para dentro de 5 días)
            crearOrdenAprobada("OT-2026-0014", equipos.get("BOM-003"), TipoMantenimiento.PREVENTIVO, Prioridad.MEDIA,
                    "Revisión de alineamiento y vibraciones en bomba de relaves.",
                    hoy.plusDays(5), planner, supervisor, null);

            // 15. CREADA activa futura - CAM-006 (programada para dentro de 7 días)
            crearOrdenCreada("OT-2026-0015", equipos.get("CAM-006"), TipoMantenimiento.PREVENTIVO, Prioridad.ALTA,
                    "Mantenimiento programado PM2 de 500 horas.",
                    hoy.plusDays(7), planner);

            // 16. CREADA activa futura - CHA-002 (programada para dentro de 10 días)
            crearOrdenCreada("OT-2026-0016", equipos.get("CHA-002"), TipoMantenimiento.PREVENTIVO, Prioridad.MEDIA,
                    "Cambio preventivo de fajas y verificación de tensión motriz.",
                    hoy.plusDays(10), planner);

            // 17. CREADA VENCIDA activa - CAM-008 (fechaProgramada hace 6 días)
            crearOrdenCreada("OT-2026-0017", equipos.get("CAM-008"), TipoMantenimiento.CORRECTIVO, Prioridad.ALTA,
                    "Revisión urgente de sensor de presión de aceite de motor.",
                    hoy.minusDays(6), planner);

            // 18. APROBADA VENCIDA activa - BOM-005 (fechaProgramada hace 8 días)
            crearOrdenAprobada("OT-2026-0018", equipos.get("BOM-005"), TipoMantenimiento.CORRECTIVO, Prioridad.ALTA,
                    "Fuga en empaquetaduras y ruidos anormales en descansos.",
                    hoy.minusDays(8), planner, supervisor, tecnico2);

            log.info("18 Órdenes de trabajo de demostración inicializadas exitosamente con historial y repuestos.");
        }
    }

    private void crearOrdenCompleta(String codigo, Equipo equipo, TipoMantenimiento tipo, Prioridad prioridad,
                                    String descripcion, EstadoOrden estado, LocalDate fechaProgramada, LocalDateTime fechaFalla,
                                    Usuario creador, Usuario tecnico, LocalDateTime fechaInicio, LocalDateTime fechaFin,
                                    BigDecimal horasTrabajadas, BigDecimal horasParada, BigDecimal tarifaHora,
                                    Usuario cerrador, LocalDateTime fechaCierre, String observaciones, String motivoRechazo,
                                    List<ConsumoRepuestoDTO> repuestosUsados) {

        OrdenTrabajo orden = new OrdenTrabajo();
        orden.setCodigo(codigo);
        orden.setEquipo(equipo);
        orden.setTipo(tipo);
        orden.setPrioridad(prioridad);
        orden.setDescripcion(descripcion);
        orden.setEstado(estado);
        orden.setFechaProgramada(fechaProgramada);
        orden.setFechaFalla(fechaFalla);
        orden.setCreadoPor(creador);
        orden.setFechaCreacion(fechaProgramada.atTime(8, 0));
        orden.setTecnico(tecnico);
        orden.setFechaInicio(fechaInicio);
        orden.setFechaFin(fechaFin);
        orden.setHorasTrabajadas(horasTrabajadas);
        orden.setHorasParada(horasParada);
        orden.setTarifaHora(tarifaHora);
        orden.setObservaciones(observaciones);
        orden.setMotivoRechazo(motivoRechazo);
        orden.setCerradoPor(cerrador);
        orden.setFechaCierre(fechaCierre);

        BigDecimal costoRepuestos = BigDecimal.ZERO;
        List<OrdenRepuesto> lineasRepuestos = new ArrayList<>();
        if (repuestosUsados != null) {
            for (ConsumoRepuestoDTO cr : repuestosUsados) {
                BigDecimal subtotal = cr.cantidad().multiply(cr.repuesto().getCostoUnitario());
                costoRepuestos = costoRepuestos.add(subtotal);
                lineasRepuestos.add(new OrdenRepuesto(orden, cr.repuesto(), cr.cantidad(), cr.repuesto().getCostoUnitario(), subtotal));
            }
        }
        orden.setCostoRepuestos(costoRepuestos);
        BigDecimal costoManoObra = (horasTrabajadas != null && tarifaHora != null) ? horasTrabajadas.multiply(tarifaHora) : BigDecimal.ZERO;
        orden.setCostoManoObra(costoManoObra);
        orden.setCostoTotal(costoRepuestos.add(costoManoObra));

        OrdenTrabajo guardada = ordenTrabajoRepository.save(orden);
        if (!lineasRepuestos.isEmpty()) {
            ordenRepuestoRepository.saveAll(lineasRepuestos);
        }

        // Historial
        historialRepository.save(new HistorialEstadoOrden(guardada, null, EstadoOrden.CREADA, creador, fechaProgramada.atTime(8, 0), "Creación de la orden"));
        historialRepository.save(new HistorialEstadoOrden(guardada, EstadoOrden.CREADA, EstadoOrden.APROBADA, cerrador, fechaProgramada.atTime(8, 30), "Aprobación de la orden"));
        if (tecnico != null) {
            historialRepository.save(new HistorialEstadoOrden(guardada, EstadoOrden.APROBADA, EstadoOrden.APROBADA, creador, fechaProgramada.atTime(8, 45), "Técnico asignado: " + tecnico.getNombreCompleto()));
            historialRepository.save(new HistorialEstadoOrden(guardada, EstadoOrden.APROBADA, EstadoOrden.EN_EJECUCION, tecnico, fechaInicio, "Inicio de trabajos"));
            historialRepository.save(new HistorialEstadoOrden(guardada, EstadoOrden.EN_EJECUCION, EstadoOrden.EJECUTADA, tecnico, fechaFin, "Trabajos completados"));
        }
        historialRepository.save(new HistorialEstadoOrden(guardada, EstadoOrden.EJECUTADA, EstadoOrden.CERRADA, cerrador, fechaCierre, "Cierre y liquidación"));
    }

    private void crearOrdenRechazada(String codigo, Equipo equipo, TipoMantenimiento tipo, Prioridad prioridad,
                                    String descripcion, LocalDate fechaProgramada, LocalDateTime fechaFalla,
                                    Usuario creador, Usuario supervisor, String motivoRechazo) {
        OrdenTrabajo orden = new OrdenTrabajo();
        orden.setCodigo(codigo);
        orden.setEquipo(equipo);
        orden.setTipo(tipo);
        orden.setPrioridad(prioridad);
        orden.setDescripcion(descripcion);
        orden.setEstado(EstadoOrden.RECHAZADA);
        orden.setFechaProgramada(fechaProgramada);
        orden.setFechaFalla(fechaFalla);
        orden.setCreadoPor(creador);
        orden.setFechaCreacion(fechaProgramada.atTime(8, 0));
        orden.setMotivoRechazo(motivoRechazo);

        OrdenTrabajo guardada = ordenTrabajoRepository.save(orden);
        historialRepository.save(new HistorialEstadoOrden(guardada, null, EstadoOrden.CREADA, creador, fechaProgramada.atTime(8, 0), "Creación de la orden"));
        historialRepository.save(new HistorialEstadoOrden(guardada, EstadoOrden.CREADA, EstadoOrden.RECHAZADA, supervisor, fechaProgramada.atTime(9, 0), motivoRechazo));
    }

    private void crearOrdenEjecutada(String codigo, Equipo equipo, TipoMantenimiento tipo, Prioridad prioridad,
                                    String descripcion, LocalDate fechaProgramada, LocalDateTime fechaFalla,
                                    Usuario creador, Usuario tecnico, LocalDateTime fechaInicio,
                                    BigDecimal horasTrabajadas, BigDecimal horasParada, BigDecimal tarifaHora,
                                    String observaciones, List<ConsumoRepuestoDTO> repuestosUsados) {
        OrdenTrabajo orden = new OrdenTrabajo();
        orden.setCodigo(codigo);
        orden.setEquipo(equipo);
        orden.setTipo(tipo);
        orden.setPrioridad(prioridad);
        orden.setDescripcion(descripcion);
        orden.setEstado(EstadoOrden.EJECUTADA);
        orden.setFechaProgramada(fechaProgramada);
        orden.setFechaFalla(fechaFalla);
        orden.setCreadoPor(creador);
        orden.setFechaCreacion(fechaProgramada.atTime(8, 0));
        orden.setTecnico(tecnico);
        orden.setFechaInicio(fechaInicio);
        orden.setFechaFin(fechaInicio.plusHours(horasTrabajadas.longValue()));
        orden.setHorasTrabajadas(horasTrabajadas);
        orden.setHorasParada(horasParada);
        orden.setTarifaHora(tarifaHora);
        orden.setObservaciones(observaciones);

        OrdenTrabajo guardada = ordenTrabajoRepository.save(orden);
        if (repuestosUsados != null) {
            for (ConsumoRepuestoDTO cr : repuestosUsados) {
                BigDecimal subtotal = cr.cantidad().multiply(cr.repuesto().getCostoUnitario());
                ordenRepuestoRepository.save(new OrdenRepuesto(guardada, cr.repuesto(), cr.cantidad(), cr.repuesto().getCostoUnitario(), subtotal));
            }
        }

        historialRepository.save(new HistorialEstadoOrden(guardada, null, EstadoOrden.CREADA, creador, fechaProgramada.atTime(8, 0), "Creación de la orden"));
        historialRepository.save(new HistorialEstadoOrden(guardada, EstadoOrden.CREADA, EstadoOrden.APROBADA, creador, fechaProgramada.atTime(8, 30), "Aprobada por supervisor"));
        historialRepository.save(new HistorialEstadoOrden(guardada, EstadoOrden.APROBADA, EstadoOrden.APROBADA, creador, fechaProgramada.atTime(8, 45), "Técnico asignado: " + tecnico.getNombreCompleto()));
        historialRepository.save(new HistorialEstadoOrden(guardada, EstadoOrden.APROBADA, EstadoOrden.EN_EJECUCION, tecnico, fechaInicio, "Inicio de ejecución"));
        historialRepository.save(new HistorialEstadoOrden(guardada, EstadoOrden.EN_EJECUCION, EstadoOrden.EJECUTADA, tecnico, orden.getFechaFin(), observaciones));
    }

    private void crearOrdenEnEjecucion(String codigo, Equipo equipo, TipoMantenimiento tipo, Prioridad prioridad,
                                      String descripcion, LocalDate fechaProgramada, LocalDateTime fechaFalla,
                                      Usuario creador, Usuario tecnico, LocalDateTime fechaInicio, BigDecimal tarifaHora,
                                      List<ConsumoRepuestoDTO> repuestosUsados) {
        OrdenTrabajo orden = new OrdenTrabajo();
        orden.setCodigo(codigo);
        orden.setEquipo(equipo);
        orden.setTipo(tipo);
        orden.setPrioridad(prioridad);
        orden.setDescripcion(descripcion);
        orden.setEstado(EstadoOrden.EN_EJECUCION);
        orden.setFechaProgramada(fechaProgramada);
        orden.setFechaFalla(fechaFalla);
        orden.setCreadoPor(creador);
        orden.setFechaCreacion(fechaProgramada.atTime(8, 0));
        orden.setTecnico(tecnico);
        orden.setFechaInicio(fechaInicio);
        orden.setTarifaHora(tarifaHora);

        OrdenTrabajo guardada = ordenTrabajoRepository.save(orden);
        if (repuestosUsados != null) {
            for (ConsumoRepuestoDTO cr : repuestosUsados) {
                BigDecimal subtotal = cr.cantidad().multiply(cr.repuesto().getCostoUnitario());
                ordenRepuestoRepository.save(new OrdenRepuesto(guardada, cr.repuesto(), cr.cantidad(), cr.repuesto().getCostoUnitario(), subtotal));
            }
        }

        historialRepository.save(new HistorialEstadoOrden(guardada, null, EstadoOrden.CREADA, creador, fechaProgramada.atTime(8, 0), "Creación de la orden"));
        historialRepository.save(new HistorialEstadoOrden(guardada, EstadoOrden.CREADA, EstadoOrden.APROBADA, creador, fechaProgramada.atTime(8, 30), "Aprobada por supervisor"));
        historialRepository.save(new HistorialEstadoOrden(guardada, EstadoOrden.APROBADA, EstadoOrden.APROBADA, creador, fechaProgramada.atTime(8, 45), "Técnico asignado: " + tecnico.getNombreCompleto()));
        historialRepository.save(new HistorialEstadoOrden(guardada, EstadoOrden.APROBADA, EstadoOrden.EN_EJECUCION, tecnico, fechaInicio, "Inicio de ejecución por técnico"));
    }

    private void crearOrdenAprobada(String codigo, Equipo equipo, TipoMantenimiento tipo, Prioridad prioridad,
                                   String descripcion, LocalDate fechaProgramada, Usuario creador, Usuario supervisor,
                                   Usuario tecnico) {
        OrdenTrabajo orden = new OrdenTrabajo();
        orden.setCodigo(codigo);
        orden.setEquipo(equipo);
        orden.setTipo(tipo);
        orden.setPrioridad(prioridad);
        orden.setDescripcion(descripcion);
        orden.setEstado(EstadoOrden.APROBADA);
        orden.setFechaProgramada(fechaProgramada);
        orden.setCreadoPor(creador);
        orden.setFechaCreacion(fechaProgramada.minusDays(1).atTime(8, 0));
        orden.setTecnico(tecnico);

        OrdenTrabajo guardada = ordenTrabajoRepository.save(orden);
        historialRepository.save(new HistorialEstadoOrden(guardada, null, EstadoOrden.CREADA, creador, fechaProgramada.minusDays(1).atTime(8, 0), "Creación de la orden"));
        historialRepository.save(new HistorialEstadoOrden(guardada, EstadoOrden.CREADA, EstadoOrden.APROBADA, supervisor, fechaProgramada.minusDays(1).atTime(9, 0), "Orden aprobada"));
        if (tecnico != null) {
            historialRepository.save(new HistorialEstadoOrden(guardada, EstadoOrden.APROBADA, EstadoOrden.APROBADA, creador, fechaProgramada.minusDays(1).atTime(9, 30), "Técnico asignado: " + tecnico.getNombreCompleto()));
        }
    }

    private void crearOrdenCreada(String codigo, Equipo equipo, TipoMantenimiento tipo, Prioridad prioridad,
                                 String descripcion, LocalDate fechaProgramada, Usuario creador) {
        OrdenTrabajo orden = new OrdenTrabajo();
        orden.setCodigo(codigo);
        orden.setEquipo(equipo);
        orden.setTipo(tipo);
        orden.setPrioridad(prioridad);
        orden.setDescripcion(descripcion);
        orden.setEstado(EstadoOrden.CREADA);
        orden.setFechaProgramada(fechaProgramada);
        if (tipo == TipoMantenimiento.CORRECTIVO) {
            orden.setFechaFalla(fechaProgramada.atTime(6, 0));
        }
        orden.setCreadoPor(creador);
        orden.setFechaCreacion(fechaProgramada.atTime(8, 0));

        OrdenTrabajo guardada = ordenTrabajoRepository.save(orden);
        historialRepository.save(new HistorialEstadoOrden(guardada, null, EstadoOrden.CREADA, creador, fechaProgramada.atTime(8, 0), "Creación de la orden"));
    }

    private record ConsumoRepuestoDTO(Repuesto repuesto, BigDecimal cantidad) {
    }
}
