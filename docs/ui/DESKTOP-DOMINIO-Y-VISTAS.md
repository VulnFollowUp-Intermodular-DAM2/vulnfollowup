# Especificación de Dominios y Vistas Web — Corte Hito 80 % (`desktop-client/`)

Documento pre-código de referencia sobre `desarrollo @ 1f92da4` para iniciar la implementación de vistas Angular 22 + Ionic 9 en `desktop-client/`. Reutiliza el sistema visual y los helpers RBAC ya operativos en `ActivosPage`, `styles.scss` y `AuthService`, evitando duplicar la documentación extendida de [`docs/api/API.md`](../api/API.md) y [`docs/architecture/use-cases-and-flows.md`](../architecture/use-cases-and-flows.md).

---

## 1. Ajuste de Contratos Front → Backend (corte 80 %)

Contraste directo entre `desktop-client/src/app/services/`, `models/` y los controladores/servicios reales en `backend/`:

| Servicio Angular (`services/`) | Endpoints reales en backend (`/api/v1`) | Estado corte 80 % | Ajustes y discrepancias reales detectadas |
| :--- | :--- | :--- | :--- |
| `hallazgos.service.ts` | `GET /hallazgos` (`?estado=`), `GET /{id}`, `GET /activo/{activoId}`, `POST /hallazgos`, `PATCH /{id}/estado` | **Activo (parcial)** | **Excluir `asignarResponsable()`**: no existe `PATCH /api/v1/hallazgos/{id}/asignacion` en `HallazgoController.java` (el servidor respondería `403`/`denyAll`). En `HallazgoController.listarHallazgos` el JavaDoc aún cita `CERRADO`, pero `HallazgoService.ESTADOS_VALIDOS` (`V003`) solo admite los 6 estados listados en §4. `HallazgoResponseDto` no devuelve `severidad` ni `puntuacionCvss`; si la vista muestra badge CVSS, cruzar por `vulnerabilidadId` con `VulnerabilidadesService.listar()` vía `forkJoin`. |
| `usuarios.service.ts` | **Sin controlador REST** (`UsuarioService` solo da soporte a `POST /auth/login` vía `AuthController`) | **Pospuesto (`Próx.`)** | No existe `UsuarioController` ni rutas `/api/v1/usuarios/**` en `SecurityConfig`. El ítem **Usuarios y Roles** permanece deshabilitado con etiqueta `Próx.` en `MainLayoutComponent` hasta fase 100 %. |
| `vulnerabilidades.service.ts` | `GET /vulnerabilidades`, `GET /{id}`, `POST /vulnerabilidades` | **Activo** | Sin `PUT` ni `DELETE` en `VulnerabilidadController`. Además de `cveId`, `puntuacionCvss` y `severidad`, `VulnerabilidadService` exige **`titulo`** y **`descripcion`** obligatorios. |
| `proveedores.service.ts` | `GET /proveedores`, `GET /{id}`, `POST /proveedores`, `PUT /{id}`, `DELETE /{id}` (`204`) | **Activo** | Unicidad (`409 Conflict`) aplicada tanto a **`nombre`** como a **`cifNif`**. `emailContacto` es opcional (validado por regex si se rellena). |
| `contratos.service.ts` | `GET /contratos` (`?proveedorId=`), `GET /{id}`, `GET /proveedor/{id}`, `GET /alertas-dora` (`?dias=30&fechaCorte=`), `POST`, `PUT /{id}`, `DELETE /{id}` (`204`) | **Activo** | La regla real de `ContratoService` y `V002` (`chk_contratos_fechas`) es **`fechaFin >= fechaInicio`** (`!isBefore`), no `>` estricta. `fechaFin` es opcional (`null` → `VIGENTE`). |
| `remediaciones.service.ts` | `GET /remediaciones` (`?hallazgoId=`), `GET /{id}`, `GET /hallazgo/{id}`, `POST /remediaciones`, `PATCH /{id}/verificar` | **Activo** | En UI **omitir `remediadoPor` y `verificadoPor`**: el backend impone el usuario autenticado vía `SecurityContextHelper`. |
| `evidencias.service.ts` | `GET /evidencias` (`?hallazgoId=&remediacionId=`), `GET /{id}`, `GET /hallazgo/{id}`, `GET /remediacion/{id}`, `POST /evidencias`, `POST /evidencias/upload` (`multipart/form-data`) | **Activo** | Usado por el subcomponente `EvidenciasPanel` (Ivanna). En UI **omitir `subidoPor`** (lo resuelve el servidor). Límite de fichero: `10 MB`. |
| `comentarios.service.ts` | `GET /comentarios` (`?hallazgoId=`), `GET /{id}`, `GET /hallazgo/{id}`, `POST /comentarios` | **Activo** | En UI enviar solo `{ hallazgoId, contenido }`; `usuarioId` / `autorNombre` proceden del contexto autenticado. |

**Campos confirmados del modal `POST /api/v1/hallazgos` (corte 80 %):**

- `activoId` (obligatorio, selector cargado desde `ActivosService.listar()`).
- `vulnerabilidadId` (obligatorio, selector cargado desde `VulnerabilidadesService.listar()`).
- `prioridad` (opcional, enum `BAJA | MEDIA | ALTA | URGENTE`, valor por defecto `MEDIA`).
- `fechaLimite` (opcional, `date` ISO `YYYY-MM-DD`).
- **Excluido:** `asignadoA` (sin selector remoto de usuarios hasta fase 100 % cuando exista `/api/v1/usuarios`).

> **Helpers y estilos reutilizables ya existentes:** `AuthService` (`isAdmin()`, `isAnalyst()`, `isViewer()`, `canWrite()`, `canManageActivos()`, `canEditActivos()`, `canImportarLotes()`, `currentUser()`) y clases en `src/styles.scss` (`.vfu-container`, `.vfu-card`, `.vfu-mono`, `.vfu-badge`, `.vfu-sev-critica`, `.vfu-sev-alta`, `.vfu-sev-media`, `.vfu-sev-baja`, `.vfu-sev-informativa`, `.vfu-status-activo`, `.vfu-status-inactivo`).

---

## 2. Catálogo CVSS (`/vulnerabilidades`)

- **Acceso RBAC (`SecurityConfig`):** lectura (`GET`) para `ADMIN`, `ANALYST` y `VIEWER`; alta (`POST`) exclusiva de **`ADMIN`** (sin botones de edición ni borrado por ausencia de `PUT`/`DELETE`). Mostrar banner informativo cuando `!authService.isAdmin()`.
- **KPIs rápidos:** `Total catálogo`, `Críticas`, `Altas`, `Medias/Bajas/Info`.
- **Filtros:** búsqueda local en `ion-searchbar` (por `cveId`, `titulo`, `descripcion`, `vectorCvss`) y selector de severidad (`TODAS`, `INFORMATIVA`, `BAJA`, `MEDIA`, `ALTA`, `CRITICA`).
- **Columnas de la tabla:**

| Columna | Campo DTO (`VulnerabilidadDto`) | Formato / UI |
| :--- | :--- | :--- |
| CVE / ID | `cveId` | `.vfu-mono` en negrita (normalizado a mayúsculas en servidor) |
| Título y descripción | `titulo`, `descripcion` | Título principal + extracto truncado en `.vfu-asset-meta` |
| Vector CVSS | `vectorCvss` | `.vfu-mono` (`—` si es nulo) |
| Puntuación | `puntuacionCvss` | Numérico con 1 decimal (`0.0`–`10.0`) |
| Severidad | `severidad` | `.vfu-badge` + clase existente `.vfu-sev-{critica|alta|media|baja|informativa}` |
| Publicación | `publicadaEn` | Fecha `YYYY-MM-DD` (`—` si es nula) |

- **Modal *Nueva vulnerabilidad* (solo `ADMIN`):**
  - `cveId` (**obligatorio**, único → mostrar mensaje legible ante `409 Conflict`).
  - `titulo` (**obligatorio**).
  - `descripcion` (**obligatorio**, `ion-textarea`).
  - `puntuacionCvss` (**obligatorio**, rango numérico estricto `0.0`–`10.0`, paso `0.1`).
  - `severidad` (**obligatorio**, `INFORMATIVA | BAJA | MEDIA | ALTA | CRITICA`).
  - `vectorCvss` (opcional) y `publicadaEn` (opcional, ISO `YYYY-MM-DD`).

---

## 3. Proveedores TIC y Contratos DORA (`/proveedores`, `/contratos`)

Se mantienen como **rutas separadas** en `app.routes.ts` alineadas con `MainLayoutComponent` (*Proveedores TIC* → `/proveedores`, *Contratos SLA* → `/contratos`).

### 3.1. Proveedores TIC (`/proveedores`)
- **RBAC:** `POST`, `PUT` y `DELETE` (baja lógica `204`, `activo = false`) **solo `ADMIN`**. `ANALYST` y `VIEWER` en modo solo lectura con banner informativo.
- **Columnas:** `Nombre`, `CIF/NIF` (`.vfu-mono`), `Contacto` (`emailContacto` / `telefonoContacto`), `Criticidad` (`.vfu-badge .vfu-sev-*`), `Estado` (`.vfu-status-activo` / `.vfu-status-inactivo`), `Acciones` (editar y desactivar solo `ADMIN`).
- **Filtros:** búsqueda local (`nombre`, `cifNif`, `emailContacto`), selector de criticidad (`BAJA | MEDIA | ALTA | CRITICA`) y toggle `Ver inactivos`.
- **Validaciones del modal:** `nombre` (**obligatorio**, único `409`), `cifNif` (**obligatorio**, único `409`), `criticidad` (`BAJA | MEDIA | ALTA | CRITICA`, defecto `MEDIA`), `emailContacto` (opcional; regex `^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$`), `telefonoContacto` (opcional), `activo` (toggle en edición).

### 3.2. Contratos SLA y Alertas DORA (`/contratos`)
- **RBAC:** `POST`, `PUT` y `DELETE` (baja lógica `204`, `activo = false`) **solo `ADMIN`**. `ANALYST` y `VIEWER` solo lectura.
- **Carga de datos:** `forkJoin` con `ContratosService.listar()` y `ProveedoresService.listar()` (para el selector del modal y filtro por proveedor).
- **Columnas:** `Código ref.` (`.vfu-mono`), `Proveedor` (`proveedorNombre`), `Vigencia` (`fechaInicio` → `fechaFin` o `Sin vencimiento`), `Nivel SLA`, `Estado DORA` (badge semántico: `VIGENTE` → `.vfu-status-activo`, `PROXIMO_A_VENCER` → `.vfu-sev-media`, `VENCIDO` → `.vfu-sev-critica`, `INACTIVO` → `.vfu-status-inactivo`), `Acciones` (solo `ADMIN`).
- **Filtros y panel DORA:** búsqueda local (`codigoReferencia`, `proveedorNombre`, `descripcion`), selector por `proveedorId`, toggle `Solo alertas DORA` que invoca `GET /api/v1/contratos/alertas-dora?dias=30` (con selector configurable `dias`, ej. `15`, `30`, `60`, `90`, devolviendo `VENCIDO` y `PROXIMO_A_VENCER`) y toggle `Ver inactivos`.
- **Validaciones del modal:** `proveedorId` (**obligatorio**), `codigoReferencia` (**obligatorio**, único `409`), `fechaInicio` (**obligatorio**), `fechaFin` (opcional; validar **`fechaFin >= fechaInicio`** según `V002` y `ContratoService`), `nivelSla` (opcional), `descripcion` (opcional), `activo` (en edición).

---

## 4. Hallazgos y Detalle (`/hallazgos`, `/hallazgos/:id`)

### 4.1. Listado de Hallazgos (`/hallazgos`)
- **RBAC:** lectura (`GET`) todos; alta (`POST`) y cambio de estado (`PATCH`) para `ADMIN` y `ANALYST` (`authService.canWrite()`).
- **Filtro principal (6 estados reales de `V003`):** `TODOS`, `ABIERTO`, `EN_REVISION`, `EN_REMEDIACION`, `RESUELTO`, `FALSO_POSITIVO`, `RIESGO_ACEPTADO` (enviando `?estado=` al backend cuando no sea `TODOS`). Búsqueda local por `activoNombre`, `vulnerabilidadCve`, `prioridad` y navegación a `/hallazgos/:id`.
- **Columnas:** `ID`, `Activo` (`activoNombre`), `Vulnerabilidad` (`vulnerabilidadCve` + badge CVSS si se cruza por `forkJoin`), `Estado`, `Prioridad` (`BAJA | MEDIA | ALTA | URGENTE`), `Fecha límite`, `Acción` (`Ver detalle`).
- **Modal *Nuevo hallazgo* (`POST /api/v1/hallazgos`):** campos definidos en §1 (`activoId`, `vulnerabilidadId`, `prioridad`, `fechaLimite`). Si el par `(activoId, vulnerabilidadId)` ya existe, mostrar banner claro dentro del modal traduciendo el **`409 Conflict`** del servidor (con enlace opcional para buscarlo en la tabla).

### 4.2. Detalle del Hallazgo (`/hallazgos/:id`)
Carga paralela mediante `forkJoin`: `HallazgosService.obtenerPorId(id)`, `RemediacionesService.listarPorHallazgo(id)`, `ComentariosService.listarPorHallazgo(id)` y, opcionalmente, `EvidenciasService.listarPorHallazgo(id)` si el subcomponente no se autogestiona.

#### Transiciones de estado permitidas (`HallazgoService.TRANSICIONES_VALIDAS`)
Mostrar únicamente los botones permitidos desde el estado actual (ocultos para `VIEWER`):

| Estado actual | Estados destino permitidos (`PATCH /api/v1/hallazgos/{id}/estado`) |
| :--- | :--- |
| `ABIERTO` | `EN_REVISION`, `EN_REMEDIACION`, `FALSO_POSITIVO`, `RIESGO_ACEPTADO` |
| `EN_REVISION` | `ABIERTO`, `EN_REMEDIACION`, `FALSO_POSITIVO`, `RIESGO_ACEPTADO` |
| `EN_REMEDIACION` | `RESUELTO`, `EN_REVISION`, `RIESGO_ACEPTADO` |
| `RESUELTO` | `ABIERTO` |
| `FALSO_POSITIVO` | `ABIERTO` |
| `RIESGO_ACEPTADO` | `ABIERTO`, `EN_REMEDIACION` |

*(Ante un `409 Conflict` inesperado por concurrencia de estado, recargar el hallazgo y mostrar el mensaje del servidor.)*

#### Plan de remediación y Comentarios
- **Plan de remediación (`POST /api/v1/remediaciones`):** formulario/modal (`planAccion` obligatorio, `fechaLimite` opcional) visible para `canWrite()`. El backend persiste la remediación y transiciona automáticamente el hallazgo a **`EN_REMEDIACION`** en transacción JDBC; la vista recarga el hallazgo y la lista de remediaciones tras `201 Created`.
- **Comentarios técnicos (`ComentariosService`):** listado cronológico (`autorNombre`, `creadoEn`, `contenido`) y formulario de envío `{ hallazgoId, contenido }` visible solo para `canWrite()`.

#### Contrato de acoplamiento con `EvidenciasPanel` (subcomponente de Ivanna)
Punto único de integración en la columna derecha de `HallazgoDetallePage` (`src/app/pages/hallazgos/` o `components/evidencias-panel/`):

| Dirección | Nombre sugerido | Tipo TypeScript | Responsabilidad exacta |
| :--- | :--- | :--- | :--- |
| Selector | `app-evidencias-panel` | Componente *standalone* | Encapsula evidencias `SHA-256` (`multipart/form-data`, `EvidenciasService`) y UI de doble verificación (`RemediacionesService.verificar`). |
| `input.required` | `hallazgoId` | `number` | Filtra/lista evidencias (`GET /evidencias/hallazgo/{id}`) y adjunta nuevas (`POST /evidencias/upload`). |
| `input` | `hallazgoEstado` | `EstadoHallazgo \| string` | Permite reflejar estado visual o bloquear acciones incoherentes en caso necesario. |
| `input` | `remediaciones` | `RemediacionResponseDto[]` | Selector opcional de `remediacionId` al subir evidencia y listado/botón `Verificar y cerrar`. |
| `input` | `canWrite` | `boolean` | Oculta subida *multipart* y verificación para `VIEWER`. |
| `input` | `currentUserId` | `number \| null` | Regla anti-autoverificación en UI: deshabilita `Verificar y cerrar` si `rem.remediadoPor === currentUserId` (mostrando aviso) y mantiene captura de `409 Conflict` del servidor. |
| `output` | `evidenciaSubida` | `EvidenciaResponseDto` | Notifica al padre si desea mostrar confirmación/toast o actualizar contadores. |
| `output` | `remediacionVerificada` | `RemediacionResponseDto` | Dispara en `HallazgoDetallePage` la recarga del hallazgo (`GET /hallazgos/{id}`) y de remediaciones para reflejar el cierre atómico a **`RESUELTO`**. |

- **Regla de seguridad obligatoria:** `EvidenciasPanel` **no** envía `subidoPor` ni `verificadoPor` en las peticiones HTTP (`SecurityContextHelper` resuelve la identidad real en servidor).

---

## 5. Bocetos Web (`1280px+`) y Enlaces Cruzados Previstos

Todas las vistas heredan el cascarón `MainLayoutComponent` (`ion-split-pane`, `.vfu-container` máx. `1320px`) y la jerarquía visual de `ActivosPage` (`.vfu-page-header`, banner RBAC opcional, `.vfu-kpi-grid`, `.vfu-filters-bar`, `.vfu-table-card`).

### 5.1. `/vulnerabilidades`, `/proveedores` y `/contratos`
```text
+----------------------------------------------------------------------+
| Título de dominio / subtítulo             [Actualizar] [+ Nuevo*]    |
+----------------------------------------------------------------------+
| [Banner RBAC si no es ADMIN]                                         |
+----------------+----------------+----------------+-------------------+
| KPI 1          | KPI 2          | KPI 3          | KPI 4             |
+----------------+----------------+----------------+-------------------+
| [ Buscar...                   ]  [Filtro 1 v]  [Toggle* / Días DORA] |
+----------------------------------------------------------------------+
| Tabla (.vfu-table): columnas del dominio + badges .vfu-sev-*         |
|                                            Acciones* (editar / baja) |
+----------------------------------------------------------------------+
  * + Nuevo / Acciones solo ADMIN; /vulnerabilidades sin editar ni baja.
  * /contratos incluye toggle "Solo alertas DORA" + selector días (30).
```

### 5.2. `/hallazgos` y `/hallazgos/:id`
```text
/hallazgos (misma rejilla de listado + botón "Ver detalle" -> /hallazgos/:id)

/hallazgos/:id (layout web 2 columnas en >= 1280px)
+----------------------------------------------------------------------+
| [<- Volver]  CVE / Hallazgo #id   [Estado] [Prioridad]  Fecha límite |
+--------------------------------------+-------------------------------+
| Columna principal (~60%)             | Columna lateral (~40%)        |
| - Ficha técnica (Activo, IP/CVSS)    | - <app-evidencias-panel>      |
| - Botones transición de estado       |   (subida multipart SHA-256   |
|   (según TRANSICIONES_VALIDAS)       |    + doble verificación)      |
| - Planes de remediación (+ Nuevo*)   |                               |
| - Comentarios técnicos (+ Enviar*)   |                               |
+--------------------------------------+-------------------------------+
  * Oculto para VIEWER.
```

### 5.3. `/importaciones` (solo `ADMIN`) e `/informes` (`GET` todos, `POST` `ADMIN`/`ANALYST`)
```text
/importaciones (protegida con roleGuard ['ADMIN'] / canImportarLotes)
+----------------------------------------------------------------------+
| Importación Masiva JSON (RFC 8259)                     [Actualizar]  |
+----------------------------------------------------------------------+
| Dropzone / selector .json  (multipart)         [Iniciar importación] |
| [Banner estado lote: EN_PROCESO / COMPLETADO / FALLIDO + error]      |
+----------------------------------------------------------------------+
| Tabla historial (GET /importaciones): Lote | Fichero | Estado | Fecha|
|                                       Totales (leídas/ok/error)      |
+----------------------------------------------------------------------+

/informes
+----------------------------------------------------------------------+
| Informes Ejecutivos PDF / CSV y Métricas SSE           [Actualizar]  |
+----------------------------------------------------------------------+
| [Solicitados] [Completados] [En cola / 5] [Rechazados 429]           |
+----------------------------------------------------------------------+
| Formulario solicitud*: [Tipo: PDF|CSV v] [Solicitar informe (202)]   |
| (Banner si 429 Too Many Requests: cola acotada ArrayBlockingQueue(5))|
+----------------------------------------------------------------------+
| Tabla informes en sesión/RAM: ID | Tipo | Estado | Progreso SSE      |
|                                              [Descargar Blob PDF/CSV]|
+----------------------------------------------------------------------+
```

### 5.4. Enlaces cruzados previstos (pendientes tras revisión cruzada de la PR)
Para mantener este cambio acotado y evitar conflictos con otras PRs, **no** se modifican todavía los documentos siguientes; al cerrar la revisión cruzada se añadirán estos enlaces:

| Archivo destino | Sección | Enlace previsto |
| :--- | :--- | :--- |
| `docs/ui/UI.md` | §1 *Archivos Incluidos en `docs/ui/`* | Fila para `[DESKTOP-DOMINIO-Y-VISTAS.md](./DESKTOP-DOMINIO-Y-VISTAS.md)` (especificación de rutas, RBAC, contratos y bocetos web `1280px+` del corte 80 %). |
| `desktop-client/DESKTOP-CLIENT.md` | *Estructura Principal* / nota final | Referencia cruzada a `../docs/ui/DESKTOP-DOMINIO-Y-VISTAS.md` como guía de implementación de vistas y contrato con `EvidenciasPanel`. |
