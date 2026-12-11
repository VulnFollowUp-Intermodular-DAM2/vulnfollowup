# Casos de Uso y Diagramas de Flujo — VulnFollowUp

Este documento recoge la especificación funcional de **Casos de Uso** y los **diagramas de flujo y secuencia** del backend de **VulnFollowUp** (Java 25 + Spring Boot 3.5.7 + PostgreSQL 16.8 sobre HTTPS `8443`), siguiendo los principios de **Capas Cerradas**, **JDBC puro + DAO + HikariCP** (`ADR-004`) y **RBAC stateless** (`ADR-002`).

> El diseño relacional completo de base de datos está documentado en [`../../database/diagrama-eer.svg`](../../database/diagrama-eer.svg) (con los 18 verbos de relación y cardinalidades `1:N` / `0..1:N`, sin patas de gallo) y [`../../database/migrations/DATABASE-MIGRATIONS.md`](../../database/migrations/DATABASE-MIGRATIONS.md).

---

## 1. Diagrama General de Casos de Uso (`CU-01` a `CU-09`)

![Diagrama de Casos de Uso de VulnFollowUp](./diagrams/diagrama-casos-de-uso.svg)

---

## 2. Especificación Detallada de Casos de Uso

### `CU-01` — Autenticación y Control de Acceso RBAC (`ADR-002`)
- **Actores:** `ADMIN`, `ANALYST`, `VIEWER`, cliente anónimo.
- **Precondiciones:** Usuario registrado en `usuarios` con contraseña hasheada mediante BCrypt (coste 12), rol asignado en `usuario_rol` -> `roles`, y servidor escuchando sobre HTTPS (`8443`).
- **Flujo principal:**
  1. El cliente envía `POST /api/v1/auth/login` con `email` y `password` (`LoginRequestDto` validado con `@Valid`).
  2. `UsuarioService` consulta `UsuarioDao.findByEmail`, valida que `activo = true` y verifica el hash BCrypt mediante `BCryptPasswordEncoder(12)`.
  3. El servidor responde `200 OK` con `UsuarioResponseDto` (sin exponer `passwordHash`).
  4. En las peticiones sucesivas a `/api/v1/**`, `SecurityConfig` (`STATELESS`, HTTP Basic) autentica con `CustomUserDetailsService` y aplica las reglas RBAC por ruta y verbo HTTP.
- **Flujos alternativos / Errores:**
  - Campos obligatorios vacíos o correo con formato inválido -> `400 Bad Request`.
  - Credenciales ausentes, contraseña errónea o cuenta desactivada -> `401 Unauthorized`.
  - Rol insuficiente (`VIEWER` en escritura, `ANALYST` en rutas de `ADMIN`) o ruta no declarada (`anyRequest().denyAll()`) -> `403 Forbidden`.
- **Postcondiciones:** El cliente dispone de su perfil y rol verificado, y cada petición REST queda protegida sin sesión HTTP en servidor.

---

### `CU-02` y `CU-03` — Consultas, Administración TIC/DORA y Gestión de Activos
- **Actores:** `ADMIN` (altas, modificaciones y bajas lógicas de proveedores TIC, contratos SLA y activos), `ANALYST` (actualización de activos y consulta), `VIEWER` (solo lectura).
- **Precondiciones:** Sesión autenticada; para vincular un contrato o proveedor a un activo deben existir previamente en `proveedores` y `contratos`.
- **Flujo principal:**
  1. Cualquier rol autenticado consulta listados, detalles o alertas DORA (`GET /api/v1/activos`, `/proveedores`, `/contratos`, `/contratos/alertas-dora`, `/vulnerabilidades`, `/hallazgos`).
  2. Para crear (`POST /api/v1/activos`, solo `ADMIN`) o actualizar (`PUT /api/v1/activos/{id}`, `ADMIN`/`ANALYST`), `ActivoService` valida dominio (`tipoActivo`, `criticidad`), IPv4/IPv6 literal con `InetAddress.ofLiteral()`, unicidad de `codigoInventario` y coherencia `contratoId <-> proveedorId`.
  3. Para proveedores y contratos (`POST`/`PUT`/`DELETE /api/v1/proveedores` y `/contratos`, solo `ADMIN`), `ProveedorService` y `ContratoService` validan CIF/NIF único, formato de email, `fechaFin >= fechaInicio` y cálculo de riesgo DORA (`VENCIDO`, `PROXIMO_A_VENCER`, `VIGENTE`, `INACTIVO`).
  4. Las bajas (`DELETE /api/v1/activos/{id}`, `/proveedores/{id}`, `/contratos/{id}`, solo `ADMIN`) ejecutan desactivación lógica (`activo = FALSE`) devolviendo `204 No Content`.
- **Flujos alternativos / Errores:**
  - IP inválida, tipo/criticidad no permitidos, fechas invertidas o contrato de otro proveedor -> `400 Bad Request`.
  - Recurso principal o clave foránea inexistente -> `404 Not Found`.
  - Código de inventario, código de contrato, nombre o CIF/NIF duplicado -> `409 Conflict`.
- **Postcondiciones:** Catálogo de activos, proveedores TIC y contratos DORA actualizado conservando la integridad referencial histórica.

---

### `CU-04` y `CU-06` — Vulnerabilidades CVSS y Ciclo de Vida de Hallazgos
- **Actores:** `ADMIN` (alta en catálogo CVSS + gestión de hallazgos), `ANALYST` (gestión de hallazgos), `VIEWER` (consulta).
- **Precondiciones:** Usuario autenticado; para registrar un hallazgo deben existir tanto el activo como la vulnerabilidad en PostgreSQL.
- **Flujo principal:**
  1. `ADMIN` da de alta una vulnerabilidad (`POST /api/v1/vulnerabilidades`) validando CVE único, puntuación CVSS en `[0.0, 10.0]` y severidad permitida (`201 Created`).
  2. `ADMIN` o `ANALYST` registra un hallazgo (`POST /api/v1/hallazgos`) vinculando `activoId` y `vulnerabilidadId` en estado inicial `ABIERTO` (`201 Created`).
  3. `ADMIN` o `ANALYST` transiciona el estado (`PATCH /api/v1/hallazgos/{id}/estado`) dentro de una transacción JDBC explícita en `HallazgoService` validando el grafo `TRANSICIONES_VALIDAS` (`ABIERTO` -> `EN_REVISION` -> `EN_REMEDIACION` -> `RESUELTO`, además de `FALSO_POSITIVO` y `RIESGO_ACEPTADO`).
- **Flujos alternativos / Errores:**
  - CVSS fuera de `[0.0, 10.0]`, severidad o estado no válidos -> `400 Bad Request`.
  - Activo, vulnerabilidad o hallazgo inexistente -> `404 Not Found`.
  - CVE duplicado, par `(activo_id, vulnerabilidad_id)` ya existente o transición de estado prohibida -> `409 Conflict`.
- **Postcondiciones:** Catálogo de vulnerabilidades y ciclo de vida del hallazgo persistidos de forma consistente.

---

### `CU-05` — Importación Masiva JSON Transaccional con Rollback
- **Actores:** `ADMIN` e `importacionExecutor` (`AsyncConfig`).
- **Precondiciones:** Usuario autenticado con rol `ADMIN`; fichero JSON conforme al contrato de [`../api/json-import-format.md`](../api/json-import-format.md).
- **Flujo principal:**
  1. `ADMIN` envía el fichero JSON mediante `POST /api/v1/importaciones/vulnerabilidades` (`multipart/form-data`).
  2. `ImportacionLoteService` comprueba que el archivo no está vacío, sanea el nombre, valida la sintaxis JSON (RFC 8259) y resuelve `ejecutado_por` real mediante `SecurityContextHelper`.
  3. Registra el lote en `importaciones_lote` con estado `EN_PROCESO`, delega la ejecución a `importacionExecutor` y devuelve `202 Accepted`.
  4. El trabajador abre una `Connection` de HikariCP con `setAutoCommit(false)`, valida cada registro (patrón CVE, versión CVSS `3.1`/`4.0`, vector, puntuación y coherencia de severidad) y ejecuta `vulnerabilidadDao.upsert(entidad, conn)`.
  5. Al completar los `N` registros sin fallos, confirma con `conn.commit()` y actualiza el lote a `COMPLETADO` (`registros_exito = N`, `registros_error = 0`).
- **Flujos alternativos / Errores:**
  - Fichero vacío o sintaxis JSON corrupta -> `400 Bad Request` inmediato sin abrir conexión BD.
  - Fallo de validación o SQL en cualquier registro `#i` -> `conn.rollback()` atómico (`0` registros insertados) y actualización del lote a `FALLIDO` con `detalles_error` exacto (consultable en `GET /api/v1/importaciones/{id}`).
- **Postcondiciones:** Se consolidan todas las vulnerabilidades en una única transacción o la tabla `vulnerabilidades` queda intacta con informe del fallo.

---

### `CU-06`, `CU-07` y `CU-08` — Remediación, Comentarios, Evidencias SHA-256 y Doble Verificación
- **Actores:** `ADMIN`, `ANALYST` (técnico ejecutor y segundo verificador), `VIEWER` (consulta).
- **Precondiciones:** Hallazgo existente en estado abierto o en revisión/remediación (`ABIERTO`, `EN_REVISION`, `EN_REMEDIACION`).
- **Flujo principal:**
  1. Un técnico (`ADMIN`/`ANALYST`) registra un plan (`POST /api/v1/remediaciones`): `RemediacionService` resuelve `remediado_por` con `SecurityContextHelper` y, en una única transacción JDBC, persiste el plan y pasa el hallazgo a `EN_REMEDIACION`.
  2. El equipo documenta el seguimiento con notas (`POST /api/v1/comentarios`) y evidencias (`POST /api/v1/evidencias` o `POST /api/v1/evidencias/upload`), calculando huella `SHA-256` real (64 caracteres hexadecimales) y saneando nombres contra *Path Traversal*.
  3. Un **segundo** usuario autorizado (`ADMIN`/`ANALYST` distinto de `remediado_por`) solicita `PATCH /api/v1/remediaciones/{id}/verificar`.
  4. `RemediacionService` impone el verificador real mediante `SecurityContextHelper`, actualiza `verificado = true` y llama a `HallazgoService.actualizarEstadoEnTransaccion(conn, hallazgoId, "RESUELTO")` dentro de la misma transacción antes de `conn.commit()`.
- **Flujos alternativos / Errores:**
  - Cuenta inactiva o rol `VIEWER` intentando verificar -> `403 Forbidden`.
  - Remediación ya verificada, intento de autoverificación (incluso manipulando `verificadoPor` en el payload) o transición de hallazgo no permitida (con `conn.rollback()` completo) -> `409 Conflict`.
- **Postcondiciones:** Remediación verificada con segregación de funciones, evidencias trazables por SHA-256 y hallazgo cerrado atómicamente en `RESUELTO`.

---

### `CU-09` — Generación Concurrente de Informes Ejecutivos (PDF/CSV) y SSE
- **Actores:** `ADMIN` / `ANALYST` (solicitud, seguimiento y descarga), `VIEWER` (consulta de estado/métricas, suscripción SSE y descarga), `Hilo-Despachador` y `ThreadPoolExecutor(2)` (`InformeService`).
- **Precondiciones:** Usuario autenticado; despachador concurrente iniciado (`@PostConstruct`).
- **Flujo principal:**
  1. `ADMIN` o `ANALYST` solicita `POST /api/v1/informes` indicando formato (`PDF` o `CSV`), filtros y título opcionales.
  2. `InformeService` guarda `RegistroInforme` en estado `EN_COLA` dentro de `ConcurrentHashMap`, intenta `ArrayBlockingQueue(5).offer(uuid)` y devuelve `202 Accepted`.
  3. El cliente se suscribe a `GET /api/v1/informes/{id}/eventos` (`SseEmitter`) o consulta `GET /api/v1/informes/{id}` y `GET /api/v1/informes/metricas`.
  4. `Hilo-Despachador` extrae el `uuid` con `take()` y lo envía al `ThreadPoolExecutor(2)` (`CallerRunsPolicy`), que consulta los DAOs JDBC, genera el binario PDF (OpenPDF) o CSV (con protección anti-CSV Injection `CWE-1236`), actualiza atómicamente estado y `AtomicInteger` mediante `ConcurrentHashMap.compute()` y emite el evento SSE `informe-listo`.
  5. El cliente descarga el archivo resultante desde `GET /api/v1/informes/{id}/descargar` (`200 OK`).
- **Flujos alternativos / Errores:**
  - Formato, filtro o título inválido -> `400 Bad Request`.
  - Cola acotada llena (5 pendientes) -> `429 Too Many Requests` e incremento de `rechazadosPorColaLlena`.
  - Descarga antes de estar `COMPLETADO` -> `409 Conflict`; UUID inexistente -> `404 Not Found`.
- **Postcondiciones:** Informe binario cacheado (máx. 50) con métricas concurrentes consistentes y notificación en tiempo real entregada.

---

## 3. Diagramas de Flujo y Secuencia de Procesos Críticos

### 3.1. Importación Masiva JSON Transaccional con Rollback (`ImportacionLoteService`)

![Flujo de Importación Masiva JSON Transaccional](./diagrams/flujo-importacion-json.svg)

### 3.2. Ciclo de Vida de Vulnerabilidades, Hallazgos, CVSS y Remediación con RBAC

![Ciclo de Vida de Vulnerabilidades, Hallazgos, CVSS y Remediación](./diagrams/flujo-hallazgos-remediacion.svg)

### 3.3. Motor Concurrente de Informes Ejecutivos (PDF/CSV) y Notificaciones SSE (`InformeService`)

![Secuencia Concurrente de Informes Ejecutivos y SSE](./diagrams/secuencia-informes-concurrentes.svg)
