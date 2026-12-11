# Diseño UI/UX y Respaldo Estático — VulnFollowUp (`docs/ui/`)

Este directorio conserva la identidad visual y el respaldo estático del prototipo de interfaces de **VulnFollowUp** correspondiente al Hito de Seguimiento (60–70 %).

- **Enlace público de solo lectura a Figma:** [VulnFollowUp — Prototipo Figma (solo lectura)](https://www.figma.com/design/UalTdT8uMbViLj1Qv78czX/VulnFollowUp?node-id=0-1&t=UUslq3kpTIEFZCdK-1)

---

## 1. Archivos Incluidos en `docs/ui/`

| Archivo | Descripción | Uso |
| :--- | :--- | :--- |
| [**`Navegacion_movil_VulnFollowUp.pdf`**](./Navegacion_movil_VulnFollowUp.pdf) | Lámina vectorial con las 5 pantallas del flujo principal móvil (`390x844 px`). | Respaldo oficial UI/UX |
| [**`Navegacion_movil_VulnFollowUp.png`**](./Navegacion_movil_VulnFollowUp.png) | Exportación rasterizada de alta resolución (`200 DPI`) de las 5 pantallas móviles. | Visualización directa y Overleaf |
| [**`logo_vulnfollowup.jpeg`**](./logo_vulnfollowup.jpeg) | Logotipo oficial de **VulnFollowUp** (escudo azul corporativo con huella digital). | Identidad visual y portada de Memoria |
| [**`navegacion_movil/`**](./navegacion_movil/) (`1-login.png` .. `5-activo.png`) | Capturas individuales PNG de las 5 pantallas (`1-login`, `2-dashboard`, `3-hallazgos`, `4-detalle_hallazgos`, `5-activo`). | Referencia unitaria por vista UI |

---

## 2. Flujo de Navegación Móvil (5 Pantallas · `390x844 px`)

El diseño móvil prioriza la operación ágil de seguimiento de vulnerabilidades y remediaciones en campo siguiendo una secuencia lineal de cinco pantallas conectadas mediante barra de navegación inferior (`Inicio`, `Hallazgos`, `Activos`) y transiciones contextuales:

1. **`1. Login`:** pantalla de acceso corporativo (`Correo electrónico`, `Contraseña`) bajo autenticación HTTP Basic *stateless* (`ADR-002`) y selector/indicador de perfil autenticado.
2. **`2. Dashboard` (`Resumen`):** cuadro de mando operativo con recuento de hallazgos (`Abiertos`, `En remediación`, `Resueltos`), contador de activos críticos, bloque resumen de **Alertas DORA** (`VENCIDO` / `PROXIMO_A_VENCER`, en modo solo lectura con gestión completa reservada al cliente web) y accesos directos a hallazgos críticos prioritarios.
3. **`3. Hallazgos`:** listado filtrable por estado (`Todos`, `ABIERTO`, `EN_REVISION`, `EN_REMEDIACION`, `RESUELTO`, `FALSO_POSITIVO`, `RIESGO_ACEPTADO`) con severidad CVSS, identificador CVE/VFU, activo afectado, prioridad y fecha límite, además del botón `+ Nuevo` para `ADMIN` y `ANALYST`.
4. **`4. Detalle del hallazgo`:** vista integral de un hallazgo sobre su activo (`TIPO DE ACTIVO`, `DIRECCIÓN IP`), botones de transición de estado (`PATCH .../estado`), sección de **Remediación y Doble Verificación** (`Verificar y cerrar` restringido a un usuario distinto al creador), listado y subida de **Evidencias `SHA-256`** (`+ Adjuntar`) y bitácora cronológica de **Comentarios Técnicos**.
5. **`5. Activos`:** inventario corporativo buscable y filtrable por criticidad (`Todos`, `CRITICA`, `ALTA`, `MEDIA`, `BAJA`), con número de hallazgos asociados por activo y acceso de edición (`PUT`) para `ADMIN`/`ANALYST`.

> **Relación con `desktop-client/` (Angular 22 + Ionic 9):** las operaciones administrativas maestras —alta y baja lógica de activos (`POST`/`DELETE`), alta y edición de proveedores TIC y contratos DORA, importación masiva JSON (`POST /api/v1/importaciones/vulnerabilidades`) e informes PDF/CSV con SSE— se concentran en el cliente web/escritorio, donde ya operan `LoginPage`, `MainLayoutComponent` y `ActivosPage` CRUD.

---

## 3. Visibilidad y Permisos por Rol (`ADMIN`, `ANALYST`, `VIEWER`)

Conforme a `ADR-002` y `SecurityConfig.java`:

- **`VIEWER` (Solo lectura):** accede a `1. Login`, `2. Dashboard`, `3. Hallazgos`, `4. Detalle del hallazgo` y `5. Activos` en modo consulta (`GET`). La interfaz oculta `+ Nuevo`, botones de transición de estado, `+ Adjuntar`, edición de activos (`✏️`) y envío de comentarios; cualquier mutación directa en API recibe `403 Forbidden`.
- **`ANALYST` (Operación técnica):** además de lectura completa, puede crear y transicionar hallazgos, crear planes de remediación, adjuntar evidencias (`SHA-256`), comentar, editar activos existentes (`PUT`) y verificar remediaciones creadas por otro usuario (`PATCH .../verificar`).
- **`ADMIN` (Control total):** dispone de todas las capacidades anteriores más gobierno de proveedores TIC, contratos SLA, altas/bajas de activos (`POST`/`DELETE`), catálogo CVSS e importación masiva JSON (gestionados en el cliente web).

---

## 4. Correspondencia Pantalla / Acción UI ↔ Endpoint REST (`/api/v1/...`)

| Pantalla / Acción UI | Método y Endpoint REST | Roles permitidos | Comportamiento / Reglas principales |
| :--- | :--- | :--- | :--- |
| `1. Login` — Verificación previa opcional | `GET /api/v1/health` | Público | Comprueba disponibilidad del backend y pool HikariCP (`200 OK` / `503`). |
| `1. Login` — Botón `Iniciar sesión` | `POST /api/v1/auth/login` | Público | Valida credenciales (`BCrypt` coste 12) y devuelve `UsuarioResponseDto` sin `passwordHash`. |
| `2. Dashboard` — Resumen de hallazgos | `GET /api/v1/hallazgos` | `ADMIN`, `ANALYST`, `VIEWER` | Agrupa totales por estado y ordena hallazgos críticos prioritarios. |
| `2. Dashboard` — Activos críticos | `GET /api/v1/activos?criticidad=CRITICA` | `ADMIN`, `ANALYST`, `VIEWER` | Obtiene el recuento de activos tecnológicos de criticidad `CRITICA`. |
| `2. Dashboard` — Tarjeta `Alertas DORA` | `GET /api/v1/contratos/alertas-dora?dias=30` | `ADMIN`, `ANALYST`, `VIEWER` | Lista contratos `VENCIDO` y `PROXIMO_A_VENCER` en solo lectura. |
| `3. Hallazgos` — Listado y filtro por estado | `GET /api/v1/hallazgos` | `ADMIN`, `ANALYST`, `VIEWER` | Muestra catálogo de hallazgos y filtra por estado (`ABIERTO`, `EN_REVISION`, etc.). |
| `3. Hallazgos` — Botón `+ Nuevo` | `POST /api/v1/hallazgos` | `ADMIN`, `ANALYST` | Registra un par único `(activoId, vulnerabilidadId)`; `409 Conflict` si ya existe. |
| `4. Detalle` — Cargar ficha e historial | `GET /api/v1/hallazgos/{id}` | `ADMIN`, `ANALYST`, `VIEWER` | Recupera datos del hallazgo, activo asociado y severidad CVSS. |
| `4. Detalle` — Transición de estado | `PATCH /api/v1/hallazgos/{id}/estado` | `ADMIN`, `ANALYST` | Aplica el grafo `HallazgoService.TRANSICIONES_VALIDAS` (`409` si transición ilegal). |
| `4. Detalle` — Crear plan de remediación | `POST /api/v1/remediaciones` | `ADMIN`, `ANALYST` | Extrae autoría de `SecurityContextHelper` y transiciona el hallazgo a `EN_REMEDIACION`. |
| `4. Detalle` — Botón `Verificar y cerrar` | `PATCH /api/v1/remediaciones/{id}/verificar` | `ADMIN`, `ANALYST` | Segregación de funciones: `409` si autoverifica; `200 OK` y cierra a `RESUELTO` si es otro usuario. |
| `4. Detalle` — Listar / adjuntar evidencias | `GET /api/v1/evidencias/hallazgo/{id}` y `POST /api/v1/evidencias/upload` | Lectura todos / Subida `ADMIN`, `ANALYST` | Subida `multipart/form-data` (límite `10 MB`), anti-*Path Traversal* (`400`) y huella `SHA-256`. |
| `4. Detalle` — Ver / añadir comentarios | `GET /api/v1/comentarios/hallazgo/{id}` y `POST /api/v1/comentarios` | Lectura todos / Alta `ADMIN`, `ANALYST` | Registra trazas cronológicas asociadas al hallazgo con usuario autenticado real. |
| `5. Activos` — Inventario y filtro criticidad | `GET /api/v1/activos` (y `?criticidad=...`) | `ADMIN`, `ANALYST`, `VIEWER` | Lista activos, IP nativa (`INET`), tipo y hallazgos asociados. |
| `5. Activos` — Botón editar (`✏️` / modal) | `PUT /api/v1/activos/{id}` | `ADMIN`, `ANALYST` | Actualiza datos técnicos e IP literal del activo; alta/baja (`POST`/`DELETE`) exclusiva web `ADMIN`. |
