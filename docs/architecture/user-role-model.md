# Modelo de Control de Acceso Basado en Roles (`user-role-model.md`)

En este documento se especifica el modelo de control de acceso basado en roles (RBAC), la matriz de permisos reales aplicada en `SecurityConfig.java`, el comportamiento por endpoints y los diagramas de flujo de los tres perfiles del sistema:

- **ADMIN**: Administrador de seguridad con control total del sistema. Gestiona proveedores TIC, contratos DORA, altas/bajas de activos, catálogo CVSS, importación asíncrona de lotes JSON y todo el ciclo operativo de hallazgos, remediaciones, evidencias e informes.
- **ANALYST**: Analista de ciberseguridad. Opera el día a día técnico: actualiza activos existentes (`PUT /api/v1/activos/{id}`), registra y transiciona hallazgos, crea planes de remediación, añade comentarios, sube evidencias (`SHA-256`), solicita informes SSE y verifica remediaciones creadas por **otro** usuario. Recibe `403 Forbidden` en altas/bajas maestras e importaciones masivas.
- **VIEWER**: Auditor u observador de cumplimiento DORA (perfil interno de solo lectura). Consulta cuadros de mando, activos, proveedores, alertas DORA, vulnerabilidades, hallazgos, remediaciones, evidencias e informes (`GET /api/v1/**`). Cualquier petición de escritura (`POST`, `PUT`, `PATCH`, `DELETE`) es bloqueada con `403 Forbidden`.

---

## 1. Contexto y Principio de Arquitectura (ADR-002)

VulnFollowUp implementa un modelo **RBAC (Role-Based Access Control)** estricto para gestionar los permisos de los usuarios que interactúan con la plataforma (`desktop-client` y `android-app`).

Siguiendo la decisión de arquitectura **ADR-002**:
- La base de datos PostgreSQL almacena exclusivamente la estructura relacional mínima: `usuarios`, `roles` y la tabla intermedia `usuario_rol`.
- **No existen tablas de permisos granulares en PostgreSQL**.
- Las políticas de autorización se evalúan en la capa de seguridad del backend Java (`SecurityConfig.java` con `CustomUserDetailsService` conectado a `UsuarioDao`, `BCryptPasswordEncoder(12)` y política `STATELESS` con HTTP Basic por **email**), además de validaciones de negocio en servicio (`SecurityContextHelper` vía `SecurityContextHolder`).
- Cualquier ruta o método HTTP no declarado explícitamente en `SecurityConfig` queda denegado por defecto mediante `anyRequest().denyAll()` (`403 Forbidden`).
- Los DTOs de salida (`UsuarioResponseDto`) **nunca exponen `password_hash`**.

---

## 2. Definición de los Tres Roles del Sistema

| Rol | Denominación | Propósito Principal | Ámbito de Acción en el Backend Real |
| :---: | :--- | :--- | :--- |
| **`ADMIN`** | Administrador de Seguridad | Gobierno maestro, DORA, catálogo CVSS e ingesta masiva. | Control total: único rol autorizado para crear/borrar proveedores y contratos, dar de alta/baja activos (`POST`/`DELETE`), registrar vulnerabilidades (`POST`) y lanzar importaciones JSON (`POST /api/v1/importaciones/vulnerabilidades`). Además ejecuta todas las operaciones de `ANALYST` y lectura. |
| **`ANALYST`** | Analista de Ciberseguridad | Operación técnica de hallazgos, remediación, evidencias e informes. | Actualización de activos (`PUT /api/v1/activos/{id}`), alta y transición de hallazgos (`POST`/`PATCH`), planes de remediación (`POST`/`PATCH .../verificar` con segregación de funciones), comentarios, subida de evidencias (`/upload` con `SHA-256`), generación de informes SSE (`POST /api/v1/informes`) y lectura completa (`GET`). |
| **`VIEWER`** | Auditor / Observador de Cumplimiento DORA | Consulta, supervisión y verificación de cumplimiento DORA (Solo Lectura). | Solo lectura sobre todos los recursos (`GET /api/v1/**`, incluida consulta, canal SSE y descarga PDF/CSV de informes). La interfaz oculta acciones de escritura y `SecurityConfig` bloquea cualquier mutación con `403 Forbidden`. |

---

## 3. Matriz de Capacidades y Operaciones del Dominio

| Área Funcional / Entidad | Operación de Dominio | `ADMIN` | `ANALYST` | `VIEWER` | Regla de Negocio / Comportamiento Real |
| :--- | :--- | :---: | :---: | :---: | :--- |
| **Salud y Login** | `GET /api/v1/health` y `POST /api/v1/auth/login` | **Sí** | **Sí** | **Sí** | Únicas rutas públicas junto a `/error`. Autenticación contra PostgreSQL con `BCrypt(12)` sin exponer `passwordHash`. |
| **Proveedores TIC y Contratos** | Crear, modificar o desactivar proveedores y contratos DORA | **Sí** | No (`403`) | No (`403`) | Exclusivo de `ADMIN` (`hasRole("ADMIN")`) según DORA Art. 28–30. |
| **Proveedores TIC y Contratos** | Consultar proveedores, contratos y alertas DORA (`/alertas-dora`) | **Sí** | **Sí** | **Sí** | Lectura permitida a todos los perfiles autenticados. |
| **Activos Tecnológicos** | Alta (`POST`) y baja lógica (`DELETE`) de activos | **Sí** | No (`403`) | No (`403`) | Alta y desactivación reservadas a `ADMIN`. |
| **Activos Tecnológicos** | Edición de activo existente (`PUT /api/v1/activos/{id}`) | **Sí** | **Sí** | No (`403`) | `ANALYST` solo puede editar activos existentes. |
| **Activos Tecnológicos** | Consultar inventario y filtrar por `criticidad` | **Sí** | **Sí** | **Sí** | Lectura transversal para todos los perfiles autenticados. |
| **Vulnerabilidades CVSS** | Alta manual de vulnerabilidad (`POST /api/v1/vulnerabilidades`) | **Sí** | No (`403`) | No (`403`) | Gestión del catálogo CVSS reservada a `ADMIN`. |
| **Vulnerabilidades CVSS** | Consultar catálogo y filtrar por severidad | **Sí** | **Sí** | **Sí** | Lectura transversal del catálogo CVSS v3.1 / v4.0. |
| **Importación Masiva JSON** | Lanzar ingesta `multipart/form-data` (`/importaciones/vulnerabilidades`) | **Sí** | No (`403`) | No (`403`) | Exclusivo de `ADMIN`. Valida sintaxis Jackson (`400`) y ejecuta rollback JDBC si falla un registro (`FALLIDO`). |
| **Importación Masiva JSON** | Consultar historial y estado de lotes (`/importaciones`) | **Sí** | **Sí** | **Sí** | Consulta de trazabilidad y métricas de lotes en `importaciones_lote`. |
| **Hallazgos (`Findings`)** | Crear hallazgo (`POST`, acepta `asignadoA`) y cambiar estado (`PATCH .../estado`) | **Sí** | **Sí** | No (`403`) | Transición controlada entre los 6 estados reales de `V003`: `ABIERTO`, `EN_REVISION`, `EN_REMEDIACION`, `RESUELTO`, `FALSO_POSITIVO`, `RIESGO_ACEPTADO`. |
| **Remediaciones y Evidencias** | Crear plan (`POST /remediaciones`), notas (`POST /comentarios`), subir evidencia (`POST /evidencias/upload`) | **Sí** | **Sí** | No (`403`) | Identidad extraída de `SecurityContextHelper` (vía `SecurityContextHolder`, anti-suplantación); hash `SHA-256` + anti-*Path Traversal*. |
| **Doble Verificación** | Verificar remediación (`PATCH /api/v1/remediaciones/{id}/verificar`) | **Sí** | **Sí** | No (`403`) | **Segregación de funciones**: si el verificador coincide con el creador, devuelve **`409 Conflict`**. Si verifica otro usuario autorizado, pasa el hallazgo a `RESUELTO`. |
| **Informes Concurrentes SSE** | Encolar generación de informe (`POST /api/v1/informes`) | **Sí** | **Sí** | No (`403`) | Devuelve `202 Accepted` (o `429 Too Many Requests` si se satura `ArrayBlockingQueue(5)`). |
| **Informes Concurrentes SSE** | Consultar estado, métricas, canal SSE (`/eventos`) y descargar PDF/CSV | **Sí** | **Sí** | **Sí** | Lectura, suscripción SSE (`informe-listo`) y descarga disponibles para los 3 roles (`409 Conflict` si aún no ha finalizado). |

---

## 4. Matriz de Autorización por Endpoints REST (12 Controladores Reales)

Correspondencia exacta entre `SecurityConfig.java`, los controladores de `com.vulnfollowup.backend.controller` y los roles autorizados sobre **`https://localhost:8443`**:

| Verbo HTTP | Endpoint | Controlador | Roles Autorizados | Respuesta de Bloqueo / Error |
| :---: | :--- | :--- | :---: | :--- |
| `GET` | `/api/v1/health` | `HealthController` | *Público* | `503 Service Unavailable` si falla BD |
| `POST` | `/api/v1/auth/login` | `AuthController` | *Público* | `400` formato / `401 Unauthorized` |
| `GET` | `/api/v1/activos` / `/{id}` | `ActivoController` | `ADMIN`, `ANALYST`, `VIEWER` | `401` sin credenciales / `404` |
| `POST` / `DELETE` | `/api/v1/activos` / `/{id}` | `ActivoController` | **`ADMIN`** | `403 Forbidden` para `ANALYST` y `VIEWER` |
| `PUT` | `/api/v1/activos/{id}` | `ActivoController` | `ADMIN`, `ANALYST` | `403 Forbidden` para `VIEWER` |
| `GET` | `/api/v1/proveedores` / `/{id}` | `ProveedorController` | `ADMIN`, `ANALYST`, `VIEWER` | `401` / `404` |
| `POST` / `PUT` / `DELETE` | `/api/v1/proveedores` / `/{id}` | `ProveedorController` | **`ADMIN`** | `403 Forbidden` para `ANALYST` y `VIEWER` |
| `GET` | `/api/v1/contratos` / `/alertas-dora` | `ContratoController` | `ADMIN`, `ANALYST`, `VIEWER` | `401` / `404` |
| `POST` / `PUT` / `DELETE` | `/api/v1/contratos` / `/{id}` | `ContratoController` | **`ADMIN`** | `403 Forbidden` para `ANALYST` y `VIEWER` |
| `GET` | `/api/v1/vulnerabilidades` / `/{id}` | `VulnerabilidadController` | `ADMIN`, `ANALYST`, `VIEWER` | `401` / `404` |
| `POST` | `/api/v1/vulnerabilidades` | `VulnerabilidadController` | **`ADMIN`** | `403 Forbidden` para `ANALYST` y `VIEWER` |
| `POST` | `/api/v1/importaciones/vulnerabilidades` | `ImportacionController` | **`ADMIN`** | `403 Forbidden` para `ANALYST` y `VIEWER` / `400` sintaxis |
| `GET` | `/api/v1/importaciones` / `/{id}` | `ImportacionController` | `ADMIN`, `ANALYST`, `VIEWER` | `401` / `404` |
| `GET` | `/api/v1/hallazgos` / `/{id}` / `/activo/{activoId}` | `HallazgoController` | `ADMIN`, `ANALYST`, `VIEWER` | `401` / `404` |
| `POST` / `PATCH` | `/api/v1/hallazgos` / `/{id}/estado` | `HallazgoController` | `ADMIN`, `ANALYST` | `403` (`VIEWER`) / `409 Conflict` (duplicado o transición inválida) |
| `GET` | `/api/v1/remediaciones` / `/{id}` / `/hallazgo/{id}` | `RemediacionController` | `ADMIN`, `ANALYST`, `VIEWER` | `401` / `404` |
| `POST` | `/api/v1/remediaciones` | `RemediacionController` | `ADMIN`, `ANALYST` | `403 Forbidden` (`VIEWER`) |
| `PATCH` | `/api/v1/remediaciones/{id}/verificar` | `RemediacionController` | `ADMIN`, `ANALYST` | `403` (`VIEWER`) / **`409 Conflict`** si verifica el mismo creador |
| `GET` | `/api/v1/comentarios` / `/hallazgo/{id}` | `ComentarioController` | `ADMIN`, `ANALYST`, `VIEWER` | `401` / `404` |
| `POST` | `/api/v1/comentarios` | `ComentarioController` | `ADMIN`, `ANALYST` | `403 Forbidden` (`VIEWER`) |
| `GET` | `/api/v1/evidencias` / `/{id}` / `/hallazgo/{id}` | `EvidenciaController` | `ADMIN`, `ANALYST`, `VIEWER` | `401` / `404` |
| `POST` | `/api/v1/evidencias` y `/evidencias/upload` | `EvidenciaController` | `ADMIN`, `ANALYST` | `403` (`VIEWER`) / `400` (*Path Traversal* o archivo vacío) / `413` (límite 10 MB) |
| `POST` | `/api/v1/informes` | `InformeController` | `ADMIN`, `ANALYST` | `403` (`VIEWER`) / `429 Too Many Requests` si cola llena |
| `GET` | `/api/v1/informes/metricas` / `/{id}` / `/{id}/eventos` / `/{id}/descargar` | `InformeController` | `ADMIN`, `ANALYST`, `VIEWER` | `401` / `409 Conflict` si se intenta descargar antes de terminar |
| `*` | *Cualquier ruta no declarada* (ej. `/api/v1/usuarios`) | `SecurityConfig` | *Ninguno (`denyAll`)* | `403 Forbidden` (o `401` sin sesión) |

---

## 5. Diagramas de Flujo del Comportamiento por Rol

### 5.1. Flujo del Rol `ADMIN` (Control Total, Gobierno DORA e Ingesta Masiva)

```mermaid
flowchart TD
    A["POST /api/v1/auth/login o HTTP Basic (BCrypt)"] --> B{"¿Credenciales válidas\ny usuario activo?"}
    B -- No --> C["401 Unauthorized\nAuditoría LOGIN_FALLIDO"]
    B -- Sí --> D{"¿Qué operación\nsolicita ADMIN?"}

    D --> E["Gobierno Maestro (Exclusivo ADMIN)\nPOST/PUT/DEL Proveedores y Contratos\nPOST/DEL Activos"]
    D --> F["Catálogo CVSS e Ingesta (Exclusivo ADMIN)\nPOST /vulnerabilidades\nPOST /importaciones/vulnerabilidades (202/400)"]
    D --> G["Operación Técnica y Lectura Total\nPUT Activos · Hallazgos · Remediaciones\nComentarios · Evidencias SHA-256\nInformes SSE (202/429) · Todos los GET"]

    E --> H["Persistencia JDBC / Alertas DORA\n400 fechaFin < fechaInicio · 409 CIF/código duplicado"]
    F --> I["ImportacionLoteService (Hilo + JDBC)\nError registro #5 -> conn.rollback() -> FALLIDO"]
    G --> J{"¿Verifica su propia\nremediación?"}
    J -- Sí --> K["409 Conflict\nSegregación de funciones"]
    J -- No --> L["200 OK · Hallazgo pasa a RESUELTO"]

    D --> M["Ruta no declarada en SecurityConfig\n(anyRequest.denyAll)"]
    M --> N["403 Forbidden"]
```

### 5.2. Flujo del Rol `ANALYST` (Operación Técnica de Hallazgos, Remediación e Informes)

```mermaid
flowchart TD
    A["Autenticación HTTP Basic / Login\nRol ANALYST válido"] --> B{"¿Qué operación\nsolicita ANALYST?"}

    B --> C["Consulta y Edición Limitada\nGET /api/v1/**\nPUT /api/v1/activos/{id}"]
    B --> D["Ciclo Técnico de Seguridad\nPOST/PATCH Hallazgos · POST Remediaciones\nPOST Comentarios · POST /evidencias/upload\nPOST /api/v1/informes (202/429)"]
    B --> E["Acciones Reservadas a ADMIN\nPOST/DEL Activos · Proveedores · Contratos\nPOST Vulnerabilidades · POST Importaciones JSON"]

    E --> F["403 Forbidden\nBloqueo en SecurityConfig"]

    D --> G["Flujo Remediación y Evidencias\nHallazgo: ABIERTO -> EN_REMEDIACION\nCalcula hash SHA-256 + Anti-Path Traversal"]
    G --> H{"¿Verifica su propio\nplan en /verificar?"}
    H -- Sí --> I["409 Conflict\nDebe verificar otro ADMIN o ANALYST"]
    H -- No --> J["200 OK\nHallazgo transiciona a RESUELTO"]
```

### 5.3. Flujo del Rol `VIEWER` (Auditor / Observador DORA — Solo Lectura Estricta)

```mermaid
flowchart TD
    A["Autenticación HTTP Basic / Login\nRol VIEWER válido"] --> B{"¿Petición HTTP\nes de tipo GET?"}

    B -- "Sí (GET /api/v1/**)" --> C["200 OK · Lectura y Auditoría DORA Completa\nActivos · Proveedores · Contratos y Alertas DORA\nVulnerabilidades · Hallazgos · Remediaciones\nEvidencias SHA-256 · Métricas · SSE y Descarga Informes"]
    B -- "No (POST / PUT / PATCH / DELETE)" --> D["403 Forbidden\nBloqueo inmediato en SecurityConfig\nLa UI oculta botones de creación/edición"]
```
