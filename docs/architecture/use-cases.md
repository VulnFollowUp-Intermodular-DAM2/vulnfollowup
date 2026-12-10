## Índice de Casos de Uso

> **Nota de referencia:** este catálogo base se complementa con [`use-cases-and-flows.md`](./use-cases-and-flows.md) (`CU-01` a `CU-09`, incluyendo gestión de usuarios/activos y diagramas vectoriales `.svg` en `diagrams/`).

| ID | Caso de Uso | Actores Principales |
| :---: | :--- | :--- |
| `CU-01` | Autenticación y Salud del Servicio | Público (`ADMIN`, `ANALYST`, `VIEWER`) |
| `CU-02` | Proveedores TIC, Contratos y Alertas DORA | `ADMIN` (gestión) · Todos (lectura) |
| `CU-03` | Inventario de Activos Tecnológicos | `ADMIN` (alta/baja) · `ANALYST` (editar) · `VIEWER` (ver) |
| `CU-04` | Catálogo CVSS e Importación Masiva JSON | `ADMIN` (ingesta) · Todos (lectura) |
| `CU-05` | Registro y Ciclo de Vida de Hallazgos | `ADMIN`, `ANALYST` · `VIEWER` (lectura) |
| `CU-06` | Remediación, Evidencias SHA-256 y Doble Verificación | `ADMIN`, `ANALYST` · `VIEWER` (lectura) |
| `CU-07` | Informes Concurrentes PDF/CSV y SSE | `ADMIN`, `ANALYST` (generar) · Todos (consulta/descarga) |
| `CU-08` | Auditoría y Supervisión de Solo Lectura | `VIEWER` |

---

## `CU-01`: Autenticación y Salud del Servicio

- **ID y Nombre**: `CU-01` — Autenticación de usuarios y verificación previa del servicio.
- **Actores**: Cualquier usuario no autenticado o registrado (`ADMIN`, `ANALYST`, `VIEWER`).
- **Precondiciones**:
  - PostgreSQL 16 activo y migrado (`V001`–`V004`) con usuarios cargados de `seed.sql` (`BCrypt` coste 12).
  - Backend Spring Boot ejecutándose sobre HTTPS en el puerto `8443`.
- **Flujo Principal**:
  1. El cliente o usuario consulta `GET /api/v1/health` para verificar que el backend y el pool HikariCP están operativos (`200 OK`, `"status": "UP"`).
  2. El usuario introduce su email y contraseña en la pantalla de Login o envía sus credenciales a `POST /api/v1/auth/login`.
  3. El controlador valida el formato de entrada mediante `@Valid` (`LoginRequestDto`).
  4. `UsuarioService` busca al usuario por email, verifica la contraseña con `BCryptPasswordEncoder(12)` y registra la auditoría `LOGIN_EXITOSO` en SLF4J.
  5. El sistema devuelve `200 OK` con `UsuarioResponseDto` (`id`, `nombreUsuario`, `email`, `activo`, `rol`), omitiendo siempre `passwordHash`.
  6. El frontend almacena la sesión efímera HTTP Basic en `sessionStorage`.
- **Flujos Alternativos y Errores**:
  - **FA-01 (Fallo en validación de entrada)**: Email vacío/malformado o contraseña vacía ➔ **`400 Bad Request`**.
  - **FA-02 (Credenciales incorrectas o usuario desactivado)**: Email inexistente, clave errónea o `activo = false` ➔ **`401 Unauthorized`** con mensaje genérico y traza `LOGIN_FALLIDO`.
  - **FA-03 (Base de datos caída)**: Si PostgreSQL no responde, `/api/v1/health` responde **`503 Service Unavailable`** (`DEGRADED`) sin exponer detalles internos ni stacktraces.
- **Postcondición**: El usuario dispone de sesión activa y rol verificado para invocar el resto de la API mediante cabecera `Authorization: Basic ...`.
- **Endpoints**: `GET /api/v1/health`, `POST /api/v1/auth/login`.

---

## `CU-02`: Proveedores TIC, Contratos y Alertas DORA

- **ID y Nombre**: `CU-02` — Gestión de proveedores TIC, contratos SLA y supervisión de vencimientos DORA.
- **Actores**: `ADMIN` (gestión completa), `ANALYST` y `VIEWER` (solo consulta).
- **Precondiciones**: Usuario autenticado con credenciales válidas en PostgreSQL.
- **Flujo Principal**:
  1. El usuario consulta el listado de proveedores TIC y contratos vigentes o filtrados mediante `GET /api/v1/proveedores` y `GET /api/v1/contratos`.
  2. Para revisar el cumplimiento DORA (Art. 28–30), consulta `GET /api/v1/contratos/alertas-dora?dias=30`, obteniendo contratos marcados como **`VENCIDO`** (ej. *CloudSecure Iberia S.A.*) o **`PROXIMO_A_VENCER`**.
  3. Un usuario `ADMIN` da de alta o modifica un proveedor (`POST`/`PUT /api/v1/proveedores`) o un contrato SLA (`POST`/`PUT /api/v1/contratos`), o ejecuta su desactivación lógica (`DELETE`).
  4. El backend valida los datos e inserta/actualiza en las tablas `proveedores` y `contratos` mediante JDBC (`PreparedStatement`).
- **Flujos Alternativos y Errores**:
  - **FA-01 (Incoherencia temporal en contrato)**: Si `fechaFin < fechaInicio` o faltan campos obligatorios ➔ **`400 Bad Request`**.
  - **FA-02 (Clave única duplicada)**: Si ya existe otro proveedor con el mismo `cif_nif` / `nombre` o contrato con el mismo `codigo_referencia` ➔ **`409 Conflict`**.
  - **FA-03 (Usuario sin privilegios)**: Si un `ANALYST` o `VIEWER` intenta `POST`, `PUT` o `DELETE` sobre proveedores o contratos ➔ **`403 Forbidden`**.
- **Postcondición**: Catálogo de terceros TIC y acuerdos SLA actualizados y auditables conforme a la normativa DORA.
- **Endpoints**: `GET/POST/PUT/DELETE /api/v1/proveedores`, `GET/POST/PUT/DELETE /api/v1/contratos`, `GET /api/v1/contratos/alertas-dora`.

---

## `CU-03`: Inventario de Activos Tecnológicos

- **ID y Nombre**: `CU-03` — Consulta, filtrado, alta, edición y baja lógica de activos corporativos.
- **Actores**: `ADMIN` (alta, edición, baja lógica y lectura), `ANALYST` (edición y lectura), `VIEWER` (lectura).
- **Precondiciones**: Usuario autenticado en la plataforma.
- **Flujo Principal**:
  1. El usuario accede a la vista `/activos` o consulta `GET /api/v1/activos` (opcionalmente filtrando por `?criticidad=CRITICA` o mostrando inactivos).
  2. Un `ADMIN` registra un nuevo activo tecnológico (`POST /api/v1/activos`) indicando nombre, código de inventario, tipo, dirección IP, criticidad y vínculo coherente `proveedorId` / `contratoId`.
  3. Un `ADMIN` o `ANALYST` actualiza un activo existente (`PUT /api/v1/activos/{id}`).
  4. Un `ADMIN` desactiva un activo obsoleto mediante baja lógica (`DELETE /api/v1/activos/{id}` ➔ `activo = FALSE` manteniendo integridad referencial histórica, `204 No Content`).
- **Flujos Alternativos y Errores**:
  - **FA-01 (Dirección IP o formato inválido)**: Validación mediante `InetAddress.ofLiteral` (sin resolución DNS); si falla ➔ **`400 Bad Request`**.
  - **FA-02 (Código de inventario duplicado)**: Violación de restricción `UNIQUE` en `codigo_inventario` ➔ **`409 Conflict`**.
  - **FA-03 (Referencia externa inexistente)**: Si el `proveedorId` o `contratoId` indicado no existe ➔ **`404 Not Found`**.
  - **FA-04 (Permiso denegado)**: Si un `ANALYST` intenta dar de alta (`POST`) o de baja (`DELETE`) un activo, o si `VIEWER` intenta cualquier escritura ➔ **`403 Forbidden`**.
- **Postcondición**: Inventario de activos actualizado con integridad referencial frente a proveedores y contratos.
- **Endpoints**: `GET /api/v1/activos`, `GET /api/v1/activos/{id}`, `GET /api/v1/activos?criticidad=...`, `POST /api/v1/activos`, `PUT /api/v1/activos/{id}`, `DELETE /api/v1/activos/{id}`.

---

## `CU-04`: Catálogo CVSS e Importación Masiva JSON

- **ID y Nombre**: `CU-04` — Registro manual de vulnerabilidades CVSS e importación asíncrona de lotes JSON con rollback JDBC.
- **Actores**: `ADMIN` (alta manual e importación masiva), `ANALYST` y `VIEWER` (lectura de catálogo e historial de lotes).
- **Precondiciones**: Usuario autenticado. Para importación, disponer de fichero `.json` válido o de pruebas negativas (`data/valid/`, `data/invalid/`).
- **Flujo Principal**:
  1. Cualquier rol autenticado consulta el catálogo CVSS en `GET /api/v1/vulnerabilidades` o el historial de lotes en `GET /api/v1/importaciones`.
  2. Un `ADMIN` registra una vulnerabilidad individual en `POST /api/v1/vulnerabilidades` o sube un lote JSON `multipart/form-data` (campo `file`) en `POST /api/v1/importaciones/vulnerabilidades`.
  3. `ImportacionLoteService` parsea previamente la estructura JSON con Jackson y, si la sintaxis es válida, crea un registro de lote en estado `EN_PROCESO` y devuelve inmediatamente **`202 Accepted`** con su `id`.
  4. En segundo plano (`importacionExecutor` / `AsyncConfig`), el servicio abre una conexión JDBC con `conn.setAutoCommit(false)`, valida semántica CVSS v3.1/v4.0 registro a registro, inserta las vulnerabilidades y confirma con `conn.commit()`, marcando el lote como `COMPLETADO`.
- **Flujos Alternativos y Errores**:
  - **FA-01 (Sintaxis JSON rota en `file`)**: Con un fichero malformado (`vulnerabilities_malformed_syntax.json`), el parseo Jackson previo falla de inmediato y el endpoint responde **`400 Bad Request`** sin crear lote ni tocar PostgreSQL.
  - **FA-02 (Fallo semántico o SQL en lote mixto)**: Con `vulnerabilities_invalid_rollback.json`, al llegar al registro #5 (`VFU-ERR-0001`), salta la excepción de validación, se ejecuta **`conn.rollback()`** (0 vulnerabilidades corruptas insertadas) y el lote queda en estado **`FALLIDO`** consultable en `GET /api/v1/importaciones/{id}`.
  - **FA-03 (Acceso no autorizado)**: Si un `ANALYST` o `VIEWER` invoca `POST /api/v1/vulnerabilidades` o `POST /api/v1/importaciones/vulnerabilidades` ➔ **`403 Forbidden`**.
- **Postcondición**: Catálogo CVSS actualizado atómicamente o base de datos intacta con auditoría del fallo en `importaciones_lote`.
- **Endpoints**: `GET/POST /api/v1/vulnerabilidades`, `POST /api/v1/importaciones/vulnerabilidades`, `GET /api/v1/importaciones`, `GET /api/v1/importaciones/{id}`.

---

## `CU-05`: Registro y Ciclo de Vida de Hallazgos

- **ID y Nombre**: `CU-05` — Vinculación de vulnerabilidades sobre activos concretos y transición de estados operativos.
- **Actores**: `ADMIN`, `ANALYST` (gestión y transición de estados), `VIEWER` (solo consulta).
- **Precondiciones**: Deben existir previamente tanto el activo como la vulnerabilidad en base de datos.
- **Flujo Principal**:
  1. El usuario consulta los hallazgos existentes (`GET /api/v1/hallazgos`, `GET /api/v1/hallazgos/{id}` o `GET /api/v1/hallazgos/activo/{activoId}`).
  2. Un `ADMIN` o `ANALYST` registra un nuevo hallazgo en `POST /api/v1/hallazgos` indicando `activoId`, `vulnerabilidadId`, `prioridad` y opcionalmente el responsable técnico (`asignadoA`). El hallazgo nace en estado **`ABIERTO`**.
  3. Conforme avanza el análisis técnico, el `ADMIN` o `ANALYST` actualiza el estado mediante `PATCH /api/v1/hallazgos/{id}/estado` dentro de los **6 estados reales de `V003`**: `ABIERTO`, `EN_REVISION`, `EN_REMEDIACION`, `RESUELTO`, `FALSO_POSITIVO`, `RIESGO_ACEPTADO`.
- **Flujos Alternativos y Errores**:
  - **FA-01 (Par activo-vulnerabilidad duplicado)**: Si ya existe el par `(activo_id, vulnerabilidad_id)` (restricción `UNIQUE` en `V003`) ➔ **`409 Conflict`**.
  - **FA-02 (Transición de estado inválida)**: Intentar saltar a un estado no permitido desde el estado actual ➔ **`409 Conflict`** (`400 Bad Request` únicamente si el estado viene vacío o no existe entre los 6 permitidos).
  - **FA-03 (Intento de escritura por `VIEWER`)**: Bloqueado por `SecurityConfig` ➔ **`403 Forbidden`**.
- **Postcondición**: Hallazgo creado o actualizado en PostgreSQL con trazabilidad completa del estado operativo.
- **Endpoints**: `GET /api/v1/hallazgos`, `GET /api/v1/hallazgos/{id}`, `GET /api/v1/hallazgos/activo/{activoId}`, `POST /api/v1/hallazgos`, `PATCH /api/v1/hallazgos/{id}/estado`.

---

## `CU-06`: Remediación, Evidencias SHA-256 y Doble Verificación

- **ID y Nombre**: `CU-06` — Planificación de parches, aportación de comentarios, custodia de evidencias `SHA-256` y doble verificación cruzada.
- **Actores**: `ADMIN`, `ANALYST` (ejecución y verificación cruzada), `VIEWER` (lectura).
- **Precondiciones**: Hallazgo existente en estado operable (`ABIERTO`, `EN_REVISION` o `EN_REMEDIACION`) y al menos dos usuarios autorizados distintos (`ADMIN`/`ANALYST`) para completar la doble verificación.
- **Flujo Principal**:
  1. Un `ADMIN` o `ANALYST` crea un plan de remediación en `POST /api/v1/remediaciones` (plan de acción y fecha límite). Automáticamente el backend toma al usuario autenticado desde `SecurityContextHelper` (apoyado en `SecurityContextHolder`, anti-suplantación) y cambia el hallazgo a **`EN_REMEDIACION`**.
  2. El técnico añade notas de seguimiento en `POST /api/v1/comentarios`.
  3. El técnico adjunta una evidencia real (`multipart/form-data` con parámetros `archivo`, `hallazgoId` y opcional `remediacionId`) en `POST /api/v1/evidencias/upload`. `EvidenciaService` valida protección anti-*Path Traversal*, guarda el archivo con límite de `10 MB`, calcula el resumen criptográfico **`SHA-256`** de 64 caracteres hexadecimales y persiste los metadatos.
  4. Un **segundo usuario autorizado distinto al creador** ejecuta `PATCH /api/v1/remediaciones/{id}/verificar`.
  5. El sistema marca la remediación como `verificado = TRUE` y transiciona automáticamente el hallazgo asociado a **`RESUELTO`** (`200 OK`).
- **Flujos Alternativos y Errores**:
  - **FA-01 (Intento de autoverificación)**: Si el usuario que invoca `PATCH /api/v1/remediaciones/{id}/verificar` coincide con quien creó la remediación, se rechaza por segregación de funciones con **`409 Conflict`**.
  - **FA-02 (Nombre de fichero peligroso o archivo excesivo)**: Si el nombre contiene `..` (*Path Traversal*) o supera `10 MB` ➔ **`400 Bad Request`** / `413`.
  - **FA-03 (Acceso `VIEWER`)**: Cualquier intento de crear remediación, comentario, evidencia o verificar ➔ **`403 Forbidden`**.
- **Postcondición**: Hallazgo cerrado en estado `RESUELTO` con plan verificado por un segundo par y evidencias íntegras mediante hash `SHA-256`.
- **Endpoints**: `GET/POST /api/v1/remediaciones`, `PATCH /api/v1/remediaciones/{id}/verificar`, `GET/POST /api/v1/comentarios`, `GET/POST /api/v1/evidencias`, `POST /api/v1/evidencias/upload`.

---

## `CU-07`: Informes Concurrentes PDF/CSV y SSE

- **ID y Nombre**: `CU-07` — Generación asíncrona de informes ejecutivos en formato PDF/CSV con notificaciones push SSE.
- **Actores**: `ADMIN`, `ANALYST` (solicitar generación y consultar/descargar), `VIEWER` (consultar métricas, suscribirse SSE y descargar).
- **Precondiciones**: Usuario autenticado y motor concurrente activo en `InformeService` (`ArrayBlockingQueue(5)` + `ThreadPoolExecutor` de 2 workers + `ConcurrentHashMap`).
- **Flujo Principal**:
  1. Un `ADMIN` o `ANALYST` envía `POST /api/v1/informes` con formato (`PDF` o `CSV`) y filtros opcionales (`estadoHallazgo`, `severidad`, `titulo`).
  2. El servidor encola la tarea en `ArrayBlockingQueue(5)` y responde inmediatamente **`202 Accepted`** con el UUID del informe en estado `EN_COLA`.
  3. El cliente abre el flujo push **SSE** (`GET /api/v1/informes/{id}/eventos`) y, opcionalmente, consulta métricas en `GET /api/v1/informes/metricas` o estado en `GET /api/v1/informes/{id}`.
  4. El hilo despachador y los workers de `ThreadPoolExecutor` recopilan agregados reales desde los DAOs existentes (`ActivoDao`, `VulnerabilidadDao`, `HallazgoDao` y `UsuarioDao`), generan el documento (OpenPDF `2.0.3` para PDF o texto CSV) y emiten el evento SSE **`informe-listo`** a través de `SseEmitter`.
  5. El cliente descarga el binario desde `GET /api/v1/informes/{id}/descargar` (`200 OK`, `Blob`).
- **Flujos Alternativos y Errores**:
  - **FA-01 (Saturación de cola concurrente)**: Si la cola acotada (`ArrayBlockingQueue(5)`) y los workers están saturados ante múltiples peticiones simultáneas ➔ **`429 Too Many Requests`**.
  - **FA-02 (Descarga prematura)**: Si se solicita `GET /api/v1/informes/{id}/descargar` antes de que el informe termine de generarse ➔ **`409 Conflict`**.
  - **FA-03 (Generación por `VIEWER`)**: Si `VIEWER` invoca `POST /api/v1/informes` ➔ **`403 Forbidden`**.
- **Postcondición**: Informe descargado sin bloquear el hilo de peticiones HTTP y contadores concurrentes actualizados en `/metricas`.
- **Endpoints**: `POST /api/v1/informes`, `GET /api/v1/informes/metricas`, `GET /api/v1/informes/{id}`, `GET /api/v1/informes/{id}/eventos`, `GET /api/v1/informes/{id}/descargar`.

---

## `CU-08`: Auditoría y Supervisión de Solo Lectura

- **ID y Nombre**: `CU-08` — Recorrido completo de supervisión y auditoría DORA con restricciones estrictas de solo lectura.
- **Actores**: `VIEWER` (Auditor / Observador de Cumplimiento DORA).
- **Precondiciones**: Usuario autenticado con el perfil `viewer@vulnfollowup.local` (rol `VIEWER`).
- **Flujo Principal**:
  1. El auditor inicia sesión (`POST /api/v1/auth/login`), recibiendo `rol: "VIEWER"`.
  2. La interfaz `desktop-client` muestra el badge gris pizarra con icono de ojo (`viewer_sec · VIEWER`) y el banner de modo solo lectura, ocultando todos los botones de creación, edición y borrado.
  3. El auditor recorre mediante peticiones `GET /api/v1/**`:
    - Inventario de activos críticos (`GET /api/v1/activos?criticidad=CRITICA`).
    - Proveedores TIC y alertas de contratos vencidos DORA (`GET /api/v1/contratos/alertas-dora`).
    - Hallazgos abiertos, historial de comentarios, planes de remediación y evidencias con su `hashSha256`.
    - Consulta y descarga de informes ejecutivos previamente generados (`GET /api/v1/informes/{id}/descargar`).
- **Flujos Alternativos y Errores**:
  - **FA-01 (Intento directo de escritura contra la API)**: Si el usuario o un cliente externo intenta enviar cualquier `POST`, `PUT`, `PATCH` o `DELETE` usando credenciales `VIEWER`, Spring Security intercepta la llamada antes del servicio y responde **`403 Forbidden`**.
- **Postcondición**: Auditoría completa de resiliencia operativa DORA realizada sin posibilidad alguna de alterar datos en PostgreSQL.
- **Endpoints**: Todos los `GET /api/v1/**` (lectura permitida) frente a cualquier `POST/PUT/PATCH/DELETE` (`403 Forbidden`).
