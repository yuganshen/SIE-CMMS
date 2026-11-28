# AGENTS.md

Guía para agentes de IA que desarrollan este sistema. Define **qué se construye, con qué arquitectura y bajo qué reglas**. Si algo no está aquí, no lo inventes: pregunta.

## 1. Qué se construye

**Mini CMMS** (gestión de mantenimiento de equipos) para una operación minera (Cerro Verde). Gestiona equipos, órdenes de trabajo con flujo de estados, planes preventivos que generan órdenes automáticamente, repuestos y costos, e indicadores (disponibilidad, MTBF, MTTR).

- Aplicación web **monolítica**: Spring Boot + Thymeleaf, un solo proyecto, un solo JAR.
- Interfaz y mensajes en **español**. Código (clases, métodos, variables) en español o inglés, pero **consistente**: usa los nombres de dominio de este documento (`OrdenTrabajo`, `Equipo`, `PlanPreventivo`...).
- Datos simulados. No hay integraciones externas.

## 2. Stack y restricciones

| Aspecto | Decisión |
|---|---|
| Lenguaje y framework | Java 21, Spring Boot 4.x |
| Web | Spring Web MVC + **Thymeleaf** (renderizado en servidor, sin SPA ni API REST separada) |
| Persistencia | Spring Data JPA (Hibernate) |
| Base de datos | H2 en desarrollo; PostgreSQL o MySQL en entorno final (perfiles Spring) |
| Frontend | Bootstrap 5 (CDN o webjar), tipografía Inter y Chart.js para gráficos del dashboard |
| Validación | Bean Validation (`jakarta.validation`) |
| Pruebas | JUnit 5, Mockito, `@DataJpaTest`, `@WebMvcTest` |
| Build | Maven (o Gradle, uno solo) |

**Prohibido:**
- **Spring Security**, JWT, OAuth o cualquier token. La seguridad es propia y liviana (sección 6). Solo se permite la librería de hash BCrypt (`spring-security-crypto`) para contraseñas, sin activar el framework de seguridad.
- Frontend en otro framework (React, Angular, Vue).
- Borrado físico de equipos, usuarios, repuestos o planes.
- `double`/`float` para dinero u horas: usar `BigDecimal`.
- `@ManyToMany` donde la relación tiene atributos.
- Lógica de negocio en controladores o plantillas.

## 3. Arquitectura en capas

```
controlador  ->  servicio  ->  repositorio  ->  BD
   (MVC)        (reglas)       (JPA)
```

- **Controlador:** recibe la petición, valida el formulario, llama al servicio, devuelve vista o redirección. Sin reglas de negocio.
- **Servicio:** toda la lógica de negocio, validación de transiciones de estado, cálculo de costos, `@Transactional`.
- **Repositorio:** interfaces `JpaRepository` y consultas JPQL para indicadores.
- **Modelo:** entidades JPA y enums.
- **DTO/Form:** objetos de formulario para la capa web; no exponer entidades directamente en formularios complejos.
- Inyección por **constructor**. Sin `@Autowired` en campos.

### Estructura de paquetes

```
src/main/java/.../mantenimiento/
├── MantenimientoApplication.java
├── config/          # WebConfig (registra interceptor), propiedades, carga de datos (CommandLineRunner)
├── seguridad/       # AuthInterceptor, SesionUsuario, @RolesPermitidos, resolución de roles
├── modelo/          # entidades y enums
├── repositorio/
├── servicio/
├── controlador/
├── dto/             # formularios y objetos de reporte (indicadores)
├── excepcion/       # excepciones de negocio + @ControllerAdvice
└── tarea/           # PreventivoScheduler (@Scheduled)
src/main/resources/
├── templates/       # layout base + una carpeta por módulo
├── static/          # css, js, imágenes
├── application.properties
├── application-dev.properties   # H2
└── data.sql o carga por CommandLineRunner
```

## 4. Modelo de dominio

Todas las entidades tienen `id` (`Long`, PK autogenerada). Enums con `@Enumerated(EnumType.STRING)`. `@ManyToOne` en `FetchType.LAZY`.

### Enums
- `Rol`: `PLANNER`, `TECNICO`, `SUPERVISOR`
- `TipoEquipo`: `CAMION`, `PALA`, `CHANCADORA`, `MOLINO`, `BOMBA`, `OTRO`
- `Criticidad` / `Prioridad`: `ALTA`, `MEDIA`, `BAJA`
- `EstadoEquipo`: `OPERATIVO`, `EN_MANTENIMIENTO`, `FUERA_DE_SERVICIO`
- `TipoMantenimiento`: `PREVENTIVO`, `CORRECTIVO`
- `EstadoOrden`: `CREADA`, `APROBADA`, `EN_EJECUCION`, `EJECUTADA`, `CERRADA`, `RECHAZADA`
- `TipoRegla`: `POR_DIAS`, `POR_HORAS`

### Entidades

**Usuario:** `username` (único), `nombreCompleto`, `passwordHash`, `rol`, `activo`, `fechaCreacion`.

**Equipo:** `codigo` (único), `nombre`, `tipo`, `ubicacion`, `criticidad`, `estado`, `horasUso` (≥ 0), `activo`, `fechaRegistro`.

**Repuesto:** `codigo` (único), `descripcion`, `unidad`, `costoUnitario` (> 0), `activo`.

**PlanPreventivo:** `equipo`, `descripcion`, `tipoRegla`, `frecuencia` (> 0), `prioridad`, `fechaProxima` (si `POR_DIAS`), `horasProximas` (si `POR_HORAS`), `activo`.

**OrdenTrabajo:** `codigo` (único, formato `OT-AAAA-NNNN`), `equipo`, `plan` (nulo si correctiva), `referenciaVencimiento` (nulo si correctiva), `tipo`, `prioridad`, `descripcion`, `estado`, `fechaProgramada`, `fechaFalla` (solo correctivas), `creadoPor`, `fechaCreacion`, `tecnico` (nulo hasta asignar), `fechaInicio`, `fechaFin`, `horasTrabajadas`, `horasParada`, `observaciones`, `motivoRechazo`, `tarifaHora`, `costoRepuestos`, `costoManoObra`, `costoTotal`, `cerradoPor`, `fechaCierre`, `version` (`@Version` para bloqueo optimista).
- Restricción única (`plan_id`, `referencia_vencimiento`) para impedir duplicados de preventivos.

**OrdenRepuesto:** `orden`, `repuesto`, `cantidad` (> 0), `costoUnitario` (**copia del costo al momento de uso**), `subtotal`. Único (`orden_id`, `repuesto_id`).

**HistorialEstadoOrden:** `orden`, `estadoAnterior` (nulo al crear), `estadoNuevo`, `usuario`, `fechaHora`, `comentario`.

### Relaciones
- Equipo 1:N OrdenTrabajo, Equipo 1:N PlanPreventivo, PlanPreventivo 1:N OrdenTrabajo (opcional).
- Usuario 1:N OrdenTrabajo (como creador, técnico y cerrador).
- OrdenTrabajo 1:N OrdenRepuesto N:1 Repuesto.
- OrdenTrabajo 1:N HistorialEstadoOrden; Usuario 1:N HistorialEstadoOrden.

## 5. Flujo de estados de la orden (regla central)

```
CREADA --aprobar--> APROBADA --iniciar--> EN_EJECUCION --finalizar--> EJECUTADA --cerrar--> CERRADA
  |                                            ^                           |
  +--rechazar (motivo)--> RECHAZADA            +------devolver (comentario)+
```

| Transición | Quién | Condiciones |
|---|---|---|
| (nueva) → `CREADA` | Planner, o el sistema (preventivo) | Equipo activo, campos obligatorios, fecha programada válida |
| `CREADA` → `APROBADA` | Supervisor | |
| `CREADA` → `RECHAZADA` | Supervisor | `motivoRechazo` obligatorio |
| `APROBADA`: asignar técnico | Planner | Técnico activo con rol `TECNICO`. **No cambia el estado.** |
| `APROBADA` → `EN_EJECUCION` | Técnico asignado | Debe tener técnico asignado; guarda `fechaInicio` y `tarifaHora` |
| `EN_EJECUCION` → `EJECUTADA` | Técnico asignado | `horasTrabajadas` > 0, `horasParada` ≥ 0, guarda `fechaFin` |
| `EJECUTADA` → `CERRADA` | Supervisor | Calcula costos, guarda `cerradoPor` y `fechaCierre`, actualiza equipo |
| `EJECUTADA` → `EN_EJECUCION` | Supervisor | Comentario obligatorio (devolver) |

Reglas:
- **Cualquier otra transición lanza excepción de negocio.** La validación vive en `OrdenTrabajoService`, idealmente con un método `validarTransicion(estadoActual, estadoNuevo)` o una tabla de transiciones permitidas.
- **Cada cambio de estado inserta un `HistorialEstadoOrden`** con usuario y fecha/hora. Para preventivas automáticas se usa un usuario "sistema".
- **"Vencida" no es un estado.** Es calculado: `estado ∉ {CERRADA, RECHAZADA}` y `fechaProgramada < hoy`. Implementarlo como consulta/método, no como columna.
- Un técnico solo accede a órdenes donde `tecnico` es él.
- Al cerrar o iniciar, el estado del equipo puede actualizarse (`EN_MANTENIMIENTO` al iniciar una correctiva; `OPERATIVO` al cerrar), según criterio definido en el servicio y documentado.

## 6. Seguridad liviana (sin Spring Security)

- **Login:** `POST /login` valida usuario activo y compara con `BCrypt`. Si es válido, guarda en `HttpSession` un objeto `SesionUsuario` (id, username, nombre, rol).
- **Logout:** `POST /logout` invalida la sesión.
- **Interceptor** (`HandlerInterceptor`) registrado en `WebMvcConfigurer`:
  - Excluye `/login`, `/css/**`, `/js/**`, `/img/**` y la consola H2 (solo en dev).
  - Sin sesión → redirige a `/login`.
  - Con sesión → verifica el rol requerido por el controlador o método mediante la anotación propia `@RolesPermitidos({Rol.PLANNER, Rol.SUPERVISOR})`. Sin permiso → 403 con página de error en español.
- **El control se aplica en el servidor**, nunca solo ocultando botones. Las plantillas pueden ocultar opciones por rol como mejora de usabilidad, pero no sustituyen el interceptor.
- Los servicios que dependen del usuario reciben el usuario actual como parámetro (no leen la sesión directamente).
- Expiración de sesión por inactividad: 30 minutos (`server.servlet.session.timeout=30m`).
- Contraseñas siempre con hash BCrypt. Nunca en texto plano ni en logs.
- Protección básica de formularios: tokens CSRF propios no son necesarios (alcance académico), pero usa `POST` para toda operación que cambie datos y valida entradas en servidor.

## 7. Permisos por rol

| Funcionalidad | Planner | Técnico | Supervisor |
|---|:-:|:-:|:-:|
| Equipos (CRUD, horas de uso) | ✔ | | ✔ (consulta y edición) |
| Catálogo de repuestos (CRUD) | ✔ | | ✔ |
| Planes preventivos (CRUD) | ✔ | | |
| Crear orden | ✔ | | |
| Aprobar / rechazar | | | ✔ |
| Asignar técnico | ✔ | | |
| Mis órdenes, iniciar, registrar horas y repuestos, finalizar | | ✔ (solo suyas) | |
| Cerrar / devolver orden | | | ✔ |
| Consultar órdenes (todas) | ✔ | | ✔ |
| Dashboard y reportes | ✔ | | ✔ |
| Gestión de usuarios | | | ✔ |
| Ejecutar revisión de preventivos manualmente | ✔ | | ✔ |

## 8. Módulos, rutas y guía visual

### 8.1 Lineamientos de interfaz (UI/UX)
- **Layout común:** Plantilla maestra Thymeleaf con menú lateral (`sidebar`) dinámico según el rol en sesión (el `TECNICO` solo ve "Mis órdenes"). Responsivo para PC y tableta.
- **Identidad visual:** Tipografía **Inter** (Google Fonts), verde oscuro corporativo (`#10312B` para sidebar/encabezados y `#0F5C4D` para botones principales) y ámbar cobre (`#C8742F`) como acento.
- **Badges de estado (colores fijos):**
  - `CREADA`: Gris | `APROBADA`: Azul | `EN_EJECUCION`: Ámbar | `EJECUTADA`: Violeta | `CERRADA`: Verde | `RECHAZADA`: Rojo.
  - Si cumple la condición de vencida, mostrar una etiqueta roja adicional `VENCIDA` aparte del estado.
- *(Nota: Los detalles específicos de componentes y distribución por pantalla se ajustarán conforme se revisen los mockups de cada módulo).*

### 8.2 Rutas sugeridas

**Auth:** `GET/POST /login`, `POST /logout`, `GET /` (redirige según rol).

**Usuarios** (Supervisor): `/usuarios`, `/usuarios/nuevo`, `/usuarios/{id}/editar`, `POST /usuarios/{id}/desactivar`.

**Equipos:** `/equipos` (lista con filtros por tipo, ubicación, criticidad, estado), `/equipos/nuevo`, `/equipos/{id}` (detalle con historial e indicadores), `/equipos/{id}/editar`, `POST /equipos/{id}/horas`, `POST /equipos/{id}/desactivar`.

**Repuestos:** `/repuestos`, `/repuestos/nuevo`, `/repuestos/{id}/editar`.

**Órdenes:**
- `GET /ordenes` (filtros: estado, tipo, prioridad, equipo, técnico, rango de fechas; marca vencidas)
- `GET/POST /ordenes/nueva`
- `GET /ordenes/{id}` (detalle; los botones dependen de estado y rol)
- `POST /ordenes/{id}/aprobar`, `/rechazar`, `/asignar`, `/iniciar`, `/finalizar`, `/cerrar`, `/devolver`
- `POST /ordenes/{id}/repuestos` y `POST /ordenes/{id}/repuestos/{rid}/quitar` (solo en `EN_EJECUCION`)
- `GET /mis-ordenes` (Técnico), `GET /ordenes/{id}/ejecutar`

**Planes preventivos:** `/planes`, `/planes/nuevo`, `/planes/{id}/editar`, `POST /planes/{id}/activar|desactivar`, `/alertas` (vencidos y próximos a vencer), `POST /planes/revisar-ahora`.

**Dashboard y reportes:** `/dashboard`, `/reportes` (filtros por período, equipo y tipo), `/reportes/exportar.csv`.

## 9. Lógica de negocio clave

### 9.1 Cierre de orden (transaccional)
En `OrdenTrabajoService.cerrar(...)`, un único `@Transactional`:
1. Validar transición y permisos.
2. `costoRepuestos = Σ OrdenRepuesto.subtotal`.
3. `costoManoObra = horasTrabajadas × tarifaHora` (la tarifa se copió al iniciar desde `mantenimiento.tarifa-hora`).
4. `costoTotal = costoRepuestos + costoManoObra`.
5. Estado → `CERRADA`, guardar `cerradoPor` y `fechaCierre`.
6. Insertar `HistorialEstadoOrden`.
7. Actualizar estado del equipo si corresponde.
Si algo falla, **todo se revierte**.

### 9.2 Registro de repuestos
- Al agregar un repuesto a una orden en `EN_EJECUCION`, copiar `Repuesto.costoUnitario` a `OrdenRepuesto.costoUnitario` y calcular `subtotal = cantidad × costoUnitario`.
- **Repuesto duplicado en la misma orden:** si ya existe ese repuesto registrado en la orden, **acumular la cantidad** (`cantidadActual + nuevaCantidad`) y recalcular el `subtotal` usando el `costoUnitario` ya congelado en la línea.
- Cambios posteriores del costo del catálogo **no** afectan órdenes existentes.

### 9.3 Generación de preventivos (`PreventivoScheduler`)
- `@Scheduled` (por ejemplo cron diario) + método público `revisarPlanes()` reutilizable desde el botón "Ejecutar revisión ahora". Habilitar con `@EnableScheduling`.
- Para cada plan activo con equipo activo:
  - `POR_DIAS`: si `fechaProxima ≤ hoy`, generar orden con `referenciaVencimiento = fechaProxima` y luego `fechaProxima += frecuencia` días.
  - `POR_HORAS`: si `equipo.horasUso ≥ horasProximas`, generar orden con `referenciaVencimiento = "H-" + horasProximas` y luego `horasProximas += frecuencia`.
- **Anti-duplicados:** antes de crear, verificar que no exista orden para (`plan`, `referenciaVencimiento`); la restricción única de BD es la red de seguridad final. Un reintento no debe fallar el proceso completo (capturar y continuar).
- La orden nace `CREADA`, tipo `PREVENTIVO`, prioridad y descripción tomadas del plan, `fechaProgramada = hoy`, creada por el usuario "sistema".

### 9.3 bis Alertas
- **Vencidos:** órdenes no cerradas ni rechazadas con `fechaProgramada < hoy`.
- **Próximos a vencer:** planes activos con vencimiento dentro de los próximos 7 días (por fecha) o cerca del umbral de horas (configurable).

### 9.4 Códigos de orden
`OT-AAAA-NNNN` con secuencia por año. Generar dentro de la transacción de creación evitando colisiones (secuencia de BD o consulta del último correlativo con bloqueo).

### 9.5 Indicadores
Calcular solo con órdenes **cerradas** dentro del período. Implementar con consultas JPQL agrupadas por equipo y devolver DTOs.

- **Disponibilidad** = (horasPeriodo − Σ `horasParada`) ÷ horasPeriodo.
- **MTTR** = promedio de `horasTrabajadas` de órdenes **correctivas** cerradas.
- **MTBF** = (horasPeriodo − Σ `horasParada`) ÷ número de correctivas cerradas. Si el número es 0, mostrar "sin fallas" y no dividir.
- **Costo acumulado** = Σ `costoTotal`.
- **Dashboard:** tarjetas de indicadores, órdenes por estado, equipos con más fallas correctivas, costo por mes, lista de órdenes vencidas.
- **Exportación:** CSV obligatorio; PDF opcional y último en prioridad.

## 10. Validaciones y manejo de errores

- Bean Validation en formularios + validaciones de negocio en servicios.
- Excepciones de negocio propias (por ejemplo `TransicionInvalidaException`, `AccesoDenegadoException`, `RecursoNoEncontradoException`) manejadas en un `@ControllerAdvice` que muestra mensajes **claros en español**, sin trazas ni detalles internos.
- Errores de formulario junto al campo (`th:errors`).
- Concurrencia: si dos usuarios actúan sobre la misma orden (por ejemplo dos supervisores), el segundo recibe un aviso y no se aplica el cambio mediante `@Version` (bloqueo optimista) en `OrdenTrabajo`.
- Mensajes de éxito con `RedirectAttributes` (patrón Post/Redirect/Get).

## 11. Configuración

`application.properties` (valores de ejemplo):

```properties
spring.application.name=mantenimiento
server.servlet.session.timeout=30m
mantenimiento.tarifa-hora=45.00
mantenimiento.alertas.dias-anticipacion=7
spring.jpa.open-in-view=false
spring.thymeleaf.cache=false
```

- Perfil `dev`: H2 en memoria, consola H2 habilitada, `ddl-auto=create-drop`, carga de datos de demo.
- Perfil `prod`: PostgreSQL o MySQL, `ddl-auto=validate` (o `update` en entorno académico), sin consola H2.
- Secretos y credenciales de BD por variables de entorno, nunca en el repositorio.

## 12. Datos de demostración

Cargar con `CommandLineRunner` o `data.sql` (solo en `dev`):
- 3 usuarios (uno por rol) con contraseñas con hash, más 2 técnicos adicionales, y el usuario "sistema".
- 20 a 30 equipos con nombres y códigos mineros realistas (`CAM-014`, `PAL-003`, `CHA-001`, `MOL-002`, `BOM-011`...).
- 30 a 50 repuestos (cojinetes, sellos, filtros, neumáticos, grasa...).
- Planes preventivos variados (por días y por horas).
- Órdenes históricas en todos los estados, con fechas repartidas en varios meses, para que el dashboard muestre tendencias, vencidas y costos.

## 13. Orden de implementación

Cada fase termina con algo funcionando y probado. No avances si la anterior no cumple su criterio.

| Fase | Entrega | Criterio de terminado |
|---|---|---|
| 1. Base y seguridad | Proyecto, paquetes, layout, `Usuario`, login/logout, BCrypt, interceptor y anotación de roles | Tres usuarios entran y ven menú distinto; rutas prohibidas devuelven 403; sin sesión redirige a login |
| 2. Equipos y repuestos | CRUD con filtros, desactivación lógica, horas de uso, datos de demo | Filtros funcionan; nada se borra físicamente |
| 3. Órdenes (núcleo) | Ciclo completo, validador de transiciones, historial, repuestos, costo transaccional, "Mis órdenes", historial por equipo | Pruebas unitarias de todas las transiciones válidas e inválidas; cierre revierte ante error |
| 4. Preventivos | CRUD de planes, scheduler, anti-duplicados, alertas, botón de revisión manual | Ejecutar la revisión dos veces seguidas no duplica órdenes |
| 5. Dashboard | Indicadores, gráficos, reportes filtrables, CSV | Indicadores coinciden con un cálculo manual sobre datos de demo |
| 6. Cierre | Pruebas, pulido de validaciones y permisos, manuales, guion de demo | Todos los casos de uso recorridos con los tres roles |

**Prioridad si falta tiempo:** completar las fases 3 y 5 antes de pulir. Recortar primero PDF, luego alertas elaboradas, luego edición avanzada de usuarios. Se puede simplificar el preventivo a regla por días únicamente.

## 14. Pruebas

- **Unitarias (Mockito):** `validarTransicion`, cálculo de costos, generación de preventivos (incluido anti-duplicado y ambas reglas), fórmulas de indicadores (con caso sin fallas).
- **Repositorio (`@DataJpaTest`):** consultas de filtros, consultas de indicadores, restricción única de preventivos.
- **Web (`@WebMvcTest`):** el interceptor bloquea sin sesión y por rol; formularios inválidos devuelven errores.
- **Integración mínima:** flujo completo Creada → Cerrada con los tres roles.
- Una prueba por regla de negocio crítica; no perseguir cobertura por número.

## 15. Convenciones de código

- Nombres de dominio en español para entidades, servicios y rutas, tal como se usan en este documento.
- Un servicio por agregado principal (`EquipoService`, `OrdenTrabajoService`, `PlanPreventivoService`, `RepuestoService`, `UsuarioService`, `IndicadorService`, `AuthService`).
- Métodos de servicio que modifican datos: `@Transactional`; los de solo lectura: `@Transactional(readOnly = true)`.
- Nada de lógica en plantillas más allá de condicionales de presentación.
- Fechas con `LocalDate` / `LocalDateTime`; zona horaria del servidor `America/Lima`.
- Commits pequeños y descriptivos, una rama por fase.
- Comentarios solo donde el **porqué** no sea evidente (por ejemplo, decisiones de transición de estado equipo).

## 16. Fuera de alcance (no implementar)

Spring Security, JWT/OAuth, API REST pública, app móvil, integración con SAP u otros sistemas, telemetría en tiempo real, compras o almacén completos, notificaciones por correo o WhatsApp, multiempresa, internacionalización a otros idiomas.

## 17. Definición de terminado (por funcionalidad)

1. Cumple la regla de negocio descrita aquí y respeta el flujo de estados.
2. Protegida por rol en el servidor.
3. Validaciones y mensajes de error en español.
4. Pruebas de la regla crítica pasando.
5. Funciona con los datos de demostración.
6. No introduce nada de la lista de prohibiciones ni del fuera de alcance.