# Modelo de Control de Acceso Basado en Roles (`user-role-model.md`)

En este documento se especifica el modelo de control de acceso basado en roles (RBAC) y el alcance de los tres perfiles del sistema:

- **ADMIN**: Administrador de seguridad con control total del sistema. Gestiona usuarios, asigna roles, administra proveedores TIC y contratos DORA, y supervisa la configuración global.
- **ANALYST**: Analista de ciberseguridad. Gestiona el inventario de activos, cataloga vulnerabilidades (CVSS), vincula hallazgos y coordina el ciclo de remediación con evidencias técnicas.
- **VIEWER**: Auditor u observador de cumplimiento DORA (perfil interno de solo lectura). Consulta cuadros de mando, activos, vulnerabilidades e informes de seguimiento, sin permisos de modificación ni aportación de comentarios.

---







## 1. Contexto y Principio de Arquitectura (ADR-002)
VulnFollowUp implementa un modelo **RBAC (Role-Based Access Control)** estricto para gestionar los permisos de los usuarios que interactúan con la plataforma (a través de `desktop-client` o `android-app`).
Siguiendo la decisión de arquitectura **ADR-002**:
- La base de datos PostgreSQL almacena exclusivamente la estructura relacional mínima: `usuarios`, `roles` y la tabla intermedia `usuario_rol`.
- **No existen tablas de permisos granulares en PostgreSQL**.
- Las políticas de autorización (qué recurso y verbo HTTP puede ejecutar cada usuario) se evalúan y aplican exclusivamente en la capa de seguridad del backend Java (`com.vulnfollowup.backend.servicio` y controladores), desacoplando la lógica de negocio de la estructura de base de datos.
- Por directriz de seguridad estricta, los DTOs de salida (`UsuarioResponseDto`) **nunca exponen el hash de la contraseña** (`password_hash`), devolviendo únicamente los datos de sesión y el rol activo.
---







## 2. Definición de los Tres Roles del Sistema
El sistema establece tres perfiles funcionales bien diferenciados:

| Rol | Denominación | Propósito Principal | Ámbito de Acción en la Plataforma |
| :---: | :--- | :--- | :--- |
| **`ADMIN`** | Administrador de Seguridad | Gestión integral de accesos, infraestructura y proveedores TIC. | Control total del sistema. Alta y baja de usuarios, asignación de roles, registro y edición de proveedores TIC y contratos DORA, auditoría global y ejecución de cargas por lotes masivas. |
| **`ANALYST`** | Analista de Ciberseguridad | Gestión técnica del inventario, catálogo de vulnerabilidades y remediación. | Registro y actualización de activos tecnológicos, catalogación de vulnerabilidades (CVSS), vinculación de hallazgos sobre activos (`hallazgos`), actualización de estados de remediación, aportación de comentarios técnicos y registro de evidencias. |
| **`VIEWER`** | Auditor / Observador de Cumplimiento DORA | Consulta, supervisión y verificación de cumplimiento DORA (Solo Lectura). | Acceso de solo lectura a cuadros de mando (*dashboards*), inventario de activos, vulnerabilidades, hallazgos e informes por proveedor. No puede alterar ningún registro ni añadir comentarios. |
---






## 3. Matriz de Capacidades y Operaciones del Dominio
Esta tabla resume qué operaciones de negocio puede realizar cada uno de los roles sobre las entidades de VulnFollowUp:

| Área Funcional / Entidad | Operación de Dominio | `ADMIN` | `ANALYST` | `VIEWER` | Regla de Negocio / Justificación |
| :--- | :--- | :---: | :---: | :---: | :--- |
| **Autenticación** | Iniciar sesión (`/api/v1/auth/login`) | **Sí** | **Sí** | **Sí** | Todos los perfiles deben autenticarse con email y contraseña. |
| **Usuarios** | Crear / Desactivar usuarios del sistema | **Sí** | No | No | Exclusivo del administrador para evitar escalada de privilegios. |
| **Proveedores TIC** | Registrar o editar proveedores TIC y contratos | **Sí** | No | No | La gestión de terceros TIC (DORA Art. 28) es responsabilidad corporativa. |
| **Proveedores TIC** | Consultar proveedores y cuadro de mando de riesgo | **Sí** | **Sí** | **Sí** | Acceso para seguimiento del impacto de proveedores en activos. |
| **Activos** | Alta, edición y desactivación de activos | **Sí** | **Sí** | No | Gestión técnica compartida entre admin y analistas de seguridad. |
| **Activos** | Consultar inventario y filtrar por criticidad | **Sí** | **Sí** | **Sí** | Consulta abierta a todos los perfiles autenticados. |
| **Vulnerabilidades** | Catalogar vulnerabilidad y calcular CVSS | **Sí** | **Sí** | No | Registro técnico reservado a perfiles con capacidad de análisis. |
| **Vulnerabilidades** | Consultar catálogo y filtrar por severidad | **Sí** | **Sí** | **Sí** | Lectura transversal de amenazas conocidas. |
| **Hallazgos (`Findings`)**| Vincular vulnerabilidad con activo detectado | **Sí** | **Sí** | No | Creación del hallazgo operativo tras auditoría o escaneo. |
| **Remediación** | Cambiar estado (`ABIERTO`, `EN_ANALISIS`, `EN_REMEDIACION`, `MITIGADO`, `ACEPTADO`, `FALSO_POSITIVO`), asignar responsable | **Sí** | **Sí** | No | Gestión técnica del ciclo de remediación conforme a estados de PostgreSQL. |
| **Remediación** | Añadir comentarios técnicos y metadatos de evidencia | **Sí** | **Sí** | No | Documentación de la solución aplicada por analistas. |
| **Informes y Auditoría** | Generar reportes ejecutivos y ver métricas | **Sí** | **Sí** | **Sí** | Permite al auditor interno DORA justificar resiliencia ante reguladores. |
| **Ingesta Masiva** | Importar lotes JSON con rollback transaccional | **Sí** | No | No | Operación de mantenimiento masivo reservada a administración. |
---





## 4. Matriz de Autorización por Endpoints REST
Correspondencia exacta entre las rutas HTTP expuestas por el backend y los roles autorizados:

| Verbo HTTP | Endpoint | Descripción | Roles Autorizados | Código si No Autorizado |
| :---: | :--- | :--- | :---: | :---: |
| `GET` | `/api/v1/health` | Comprobación de estado del servicio y pool BBDD | *Público / Todos* | — |
| `POST` | `/api/v1/auth/login` | Autenticación y obtención de sesión/DTO | *Público* | `401 Unauthorized` |
| `GET` | `/api/v1/activos` | Listado general y filtrado por criticidad | `ADMIN`, `ANALYST`, `VIEWER` | `401` / `403` |
| `GET` | `/api/v1/activos/{id}` | Detalle de un activo específico | `ADMIN`, `ANALYST`, `VIEWER` | `401` / `403` |
| `POST` | `/api/v1/activos` | Alta de nuevo activo tecnológico | `ADMIN`, `ANALYST` | `403 Forbidden` |
| `GET` | `/api/v1/proveedores` | Listado de proveedores TIC y contratos | `ADMIN`, `ANALYST`, `VIEWER` | `401` / `403` |
| `POST` | `/api/v1/proveedores` | Alta o edición de proveedor TIC | `ADMIN` | `403 Forbidden` |
| `GET` | `/api/v1/vulnerabilidades` | Listado y filtro por severidad CVSS | `ADMIN`, `ANALYST`, `VIEWER` | `401` / `403` |
| `POST` | `/api/v1/vulnerabilidades` | Registro manual de vulnerabilidad | `ADMIN`, `ANALYST` | `403 Forbidden` |
| `POST` | `/api/v1/vulnerabilidades/importar` | Ingesta masiva de JSON con Rollback | `ADMIN` | `403 Forbidden` |
| `GET` | `/api/v1/hallazgos` | Consulta de vulnerabilidades en activos | `ADMIN`, `ANALYST`, `VIEWER` | `401` / `403` |
| `POST` | `/api/v1/hallazgos` | Registrar nuevo hallazgo en un activo | `ADMIN`, `ANALYST` | `403 Forbidden` |
| `PATCH`| `/api/v1/hallazgos/{id}/estado` | Transición de estado en ciclo de remediación | `ADMIN`, `ANALYST` | `403 Forbidden` |
