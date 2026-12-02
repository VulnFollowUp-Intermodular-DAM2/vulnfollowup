# Modelo de Control de Acceso Basado en Roles (`user-role-model.md`)

En este documento se especifica el modelo de control de acceso basado en roles (RBAC) y el alcance de los tres perfiles del sistema:
- **ADMIN**: Administrador de seguridad con control total del sistema. Gestiona usuarios, asigna roles, administra proveedores TIC y contratos DORA, supervisa la configuración global y ejecuta operaciones administrativas.
- **ANALYST**: Analista de ciberseguridad. Gestiona el inventario de activos, cataloga vulnerabilidades (CVSS), vincula y asigna hallazgos, importa lotes JSON y coordina el ciclo de remediación con comentarios y evidencias técnicas SHA-256.
- **VIEWER**: Auditor u observador de cumplimiento DORA (perfil interno de solo lectura). Consulta cuadros de mando, activos, vulnerabilidades, hallazgos, contratos e informes de seguimiento, sin permisos de modificación, escritura ni comentarios.

---







## 1. Contexto y Principio de Arquitectura (ADR-002)
VulnFollowUp implementa un modelo **RBAC (Role-Based Access Control)** estricto para gestionar los permisos de los usuarios que interactúan con la plataforma (a través de `desktop-client` o `android-app`).
Siguiendo la decisión de arquitectura **ADR-002**:
- La base de datos PostgreSQL almacena exclusivamente la estructura relacional mínima: `usuarios`, `roles` y la tabla intermedia `usuario_rol`.
- **No existen tablas de permisos granulares en PostgreSQL**.
- Las políticas de autorización (qué recurso y verbo HTTP puede ejecutar cada usuario) se evalúan y aplican exclusivamente en la capa de seguridad del backend Java (`SecurityConfig`, `UserDetailsService`, servicios y controladores), desacoplando la lógica de negocio de la estructura de la base de datos.
- Por directriz de seguridad estricta, los DTOs de salida (`UsuarioResponseDto`) **nunca exponen el hash de la contraseña** (`password_hash`), devolviendo únicamente los datos de sesión y el rol activo.

---






## 2. Definición de los Tres Roles del Sistema
El sistema establece tres perfiles funcionales bien diferenciados:

| Rol | Denominación | Propósito Principal | Ámbito de Acción en la Plataforma |
| :---: | :--- | :--- | :--- |
| **`ADMIN`** | Administrador de Seguridad | Gestión integral de accesos, infraestructura y proveedores TIC. | Control total del sistema. Consulta/gestión de usuarios asignables, administración de proveedores TIC y contratos DORA, auditoría global, generación de informes y carga de lotes JSON. |
| **`ANALYST`** | Analista de Ciberseguridad | Gestión técnica del inventario, catálogo de vulnerabilidades y remediación. | Registro y actualización de activos tecnológicos, catalogación de vulnerabilidades (CVSS), gestión y asignación de hallazgos (`hallazgos`), planes de remediación, comentarios, evidencias SHA-256, importación de lotes e informes. |
| **`VIEWER`** | Auditor / Observador de Cumplimiento DORA | Consulta, supervisión y verificación de cumplimiento DORA (Solo Lectura). | Acceso de solo lectura a cuadros de mando (*dashboards*), inventario de activos, vulnerabilidades, hallazgos, contratos, remediaciones e informes. Toda operación de escritura (`POST`/`PUT`/`PATCH`/`DELETE`) queda bloqueada con `403 Forbidden`. |

---







## 3. Matriz de Capacidades y Operaciones del Dominio
Esta tabla resume qué operaciones de negocio puede realizar cada uno de los roles sobre las entidades de VulnFollowUp:

| Área Funcional / Entidad | Operación de Dominio | `ADMIN` | `ANALYST` | `VIEWER` | Regla de Negocio / Justificación |
| :--- | :--- | :---: | :---: | :---: | :--- |
| **Autenticación** | Iniciar sesión (`/api/v1/auth/login`) | **Sí** | **Sí** | **Sí** | Todos los perfiles deben autenticarse con email y contraseña (`BCrypt`). |
| **Usuarios** | Listar usuarios activos/asignables (`GET /api/v1/usuarios`) | **Sí** | **Sí** | No | Permite asignar responsables a hallazgos sin exponer `passwordHash`. |
| **Proveedores TIC y Contratos** | Registrar o editar proveedores TIC y contratos DORA | **Sí** | No | No | La gestión contractual de terceros TIC (DORA Art. 28–30) es responsabilidad administrativa. |
| **Proveedores TIC y Contratos** | Consultar proveedores, contratos y alertas SLA | **Sí** | **Sí** | **Sí** | Acceso de lectura para seguimiento del riesgo de proveedores y contratos vencidos. |
| **Activos** | Alta, edición y baja lógica de activos | **Sí** | **Sí** | No | Gestión técnica compartida entre administración y analistas de seguridad. |
| **Activos** | Consultar inventario y filtrar por criticidad | **Sí** | **Sí** | **Sí** | Consulta abierta a todos los perfiles autenticados. |
| **Vulnerabilidades** | Catalogar vulnerabilidad y validar CVSS | **Sí** | **Sí** | No | Registro técnico reservado a perfiles con capacidad de análisis. |
| **Vulnerabilidades** | Consultar catálogo y filtrar por severidad | **Sí** | **Sí** | **Sí** | Lectura transversal de amenazas conocidas. |
| **Hallazgos (`Findings`)** | Registrar hallazgo y asignar responsable (`PATCH .../asignar`) | **Sí** | **Sí** | No | Creación y asignación operativa tras auditoría o escaneo. |
| **Remediación** | Crear/actualizar plan de remediación, doble verificación (`PATCH .../verificar`) y transición de estados (`ABIERTO`, `EN_REVISION`, `EN_REMEDIACION`, `RESUELTO`, `FALSO_POSITIVO`, `RIESGO_ACEPTADO`) | **Sí** | **Sí** | No | Gestión técnica del ciclo de vida completo conforme a los 6 estados reales de `V003`. |
| **Comentarios y Evidencias** | Añadir comentarios técnicos y adjuntar evidencias (`SHA-256`) | **Sí** | **Sí** | No | Documentación técnica y custodia forense inmutable aportada por analistas/admin. |
| **Informes y Auditoría** | Generar informes concurrentes SSE y descargar PDF/CSV | **Sí** | **Sí** | **Sí** *(lectura/descarga)* / No *(escritura)* | `ADMIN` y `ANALYST` lanzan la generación (`POST`) y todos los autenticados pueden consultar métricas y reportes según política de auditoría. |
| **Ingesta Masiva** | Importar lotes JSON asíncronos con rollback transaccional | **Sí** | **Sí** | No | Operación de ingesta protegida en `SecurityConfig` para `ADMIN` y `ANALYST` (`VIEWER` recibe `403`). |

---






## 4. Matriz de Autorización por Endpoints REST
Correspondencia exacta entre las rutas HTTP expuestas por el backend (`https://localhost:8443`) y los roles autorizados:

| Verbo HTTP | Endpoint | Descripción | Roles Autorizados | Código si No Autorizado |
| :---: | :--- | :--- | :---: | :---: |
| `GET` | `/api/v1/health` | Comprobación de estado del servicio y pool HikariCP | *Público / Todos* | — |
| `POST` | `/api/v1/auth/login` | Autenticación y obtención de DTO de sesión seguro | *Público* | `401 Unauthorized` |
| `GET` | `/api/v1/usuarios` | Listado de usuarios activos/asignables (sin `passwordHash`) | `ADMIN`, `ANALYST` | `401` / `403` |
| `GET` | `/api/v1/activos` | Listado general y filtrado por `criticidad` | `ADMIN`, `ANALYST`, `VIEWER` | `401` / `403` |
| `GET` | `/api/v1/activos/{id}` | Detalle de un activo específico | `ADMIN`, `ANALYST`, `VIEWER` | `401` / `403` |
| `POST` / `PUT` / `DELETE` | `/api/v1/activos` | Alta, edición o baja lógica de activo tecnológico | `ADMIN`, `ANALYST` | `403 Forbidden` |
| `GET` | `/api/v1/proveedores` | Listado de proveedores TIC y riesgo DORA | `ADMIN`, `ANALYST`, `VIEWER` | `401` / `403` |
| `POST` / `PUT` | `/api/v1/proveedores` | Alta o edición de proveedor TIC | `ADMIN` | `403 Forbidden` |
| `GET` | `/api/v1/contratos` | Consulta de contratos, SLAs y alertas de vencimiento DORA | `ADMIN`, `ANALYST`, `VIEWER` | `401` / `403` |
| `POST` / `PUT` | `/api/v1/contratos` | Alta o actualización de contratos y acuerdos SLA | `ADMIN` | `403 Forbidden` |
| `GET` | `/api/v1/vulnerabilidades` | Listado y filtro del catálogo CVSS | `ADMIN`, `ANALYST`, `VIEWER` | `401` / `403` |
| `POST` | `/api/v1/vulnerabilidades` | Registro manual de vulnerabilidad | `ADMIN`, `ANALYST` | `403 Forbidden` |
| `POST` | `/api/v1/importaciones/vulnerabilidades` | Ingesta asíncrona `multipart/form-data` con Rollback JDBC (`202 Accepted`) | `ADMIN`, `ANALYST` | `403 Forbidden` |
| `GET` | `/api/v1/importaciones` / `/{id}` | Historial y estado de ejecución de lotes en `importaciones_lote` | `ADMIN`, `ANALYST`, `VIEWER` | `401` / `403` |
| `GET` | `/api/v1/hallazgos` | Consulta y filtrado por `estado` (`ABIERTO`, `EN_REVISION`, `EN_REMEDIACION`, `RESUELTO`, `FALSO_POSITIVO`, `RIESGO_ACEPTADO`) | `ADMIN`, `ANALYST`, `VIEWER` | `401` / `403` |
| `POST` | `/api/v1/hallazgos` | Registrar nuevo hallazgo vinculando activo y vulnerabilidad | `ADMIN`, `ANALYST` | `403 Forbidden` |
| `PATCH` | `/api/v1/hallazgos/{id}/asignar` | Asignar responsable técnico (`ADMIN` o `ANALYST`) a un hallazgo | `ADMIN`, `ANALYST` | `403 Forbidden` |
| `PATCH` | `/api/v1/hallazgos/{id}/estado` | Transición de estado entre los 6 valores válidos de `V003` | `ADMIN`, `ANALYST` | `403 Forbidden` |
| `GET` | `/api/v1/remediaciones` | Consultar planes de remediación y fechas límite | `ADMIN`, `ANALYST`, `VIEWER` | `401` / `403` |
| `POST` / `PATCH` | `/api/v1/remediaciones` / `/{id}/verificar` | Crear plan de acción y ejecutar doble verificación técnica | `ADMIN`, `ANALYST` | `403 Forbidden` |
| `GET` | `/api/v1/comentarios` | Consultar historial de notas técnicas asociadas a un hallazgo | `ADMIN`, `ANALYST`, `VIEWER` | `401` / `403` |
| `POST` | `/api/v1/comentarios` | Añadir comentario técnico en un hallazgo | `ADMIN`, `ANALYST` | `403 Forbidden` |
| `GET` | `/api/v1/evidencias` | Consultar metadatos y hash `SHA-256` de evidencias adjuntas | `ADMIN`, `ANALYST`, `VIEWER` | `401` / `403` |
| `POST` | `/api/v1/evidencias` | Subir evidencia (`multipart`) calculando hash `SHA-256` | `ADMIN`, `ANALYST` | `403 Forbidden` |
| `POST` | `/api/v1/informes/vulnerabilidades` | Encolar generación concurrente de informe (`202 Accepted` + UUID) | `ADMIN`, `ANALYST` | `403 Forbidden` |
| `GET` | `/api/v1/informes/{id}` / `/metricas` | Consultar estado del informe y métricas concurrentes del pool | `ADMIN`, `ANALYST`, `VIEWER` | `401` / `403` |
| `GET` | `/api/v1/informes/{id}/notificaciones` | Canal push SSE (`SseEmitter`, evento `informe-listo`) | `ADMIN`, `ANALYST`, `VIEWER` | `401` / `403` |
| `GET` | `/api/v1/informes/{id}/pdf` / `/csv` | Descargar informe generado en formato PDF (OpenPDF) o CSV | `ADMIN`, `ANALYST`, `VIEWER` | `401` / `403` |
