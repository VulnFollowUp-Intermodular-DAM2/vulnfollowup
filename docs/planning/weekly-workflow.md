# Planificación y Cronograma de Trabajo (`weekly-workflow.md`)

Este documento establece la organización del equipo de **VulnFollowUp** adaptada para **3 integrantes (Ivanna, Mateo y Sergio)**, definiendo la cadencia semanal, las reuniones dominicales de sincronización y el reparto explícito de tareas por hitos semanales.

---

## 1. Estructura del Equipo y Modelo Operativo

Para asegurar la continuidad del proyecto teniendo en cuenta los diferentes ritmos y estilos de trabajo:

- **Ivanna y Mateo (Núcleo de Arquitectura e Integración)**:
  - Asumen los componentes críticos: arquitectura backend, persistencia JDBC, concurrencia, seguridad RBAC, lógica de negocio y revisión final de Pull Requests hacia `desarrollo`.
  - Mantienen comunicación diaria ágil para resolver bloqueos técnicos.
- **Sergio (Módulos Acotados, Pruebas y Entregables Transversales)**:
  - Tareas delimitadas con especificación previa (entradas y salidas claras).
  - Enfoque en: datasets JSON sintéticos, pruebas funcionales, documentación técnica, interfaces básicas/maquetación y entregables de los módulos transversales (SGE, IPE, Digitalización, Sostenibilidad, Inglés).
  - Tareas sin bloqueos críticos sobre el camino principal: si Sergio se retrasa en una tarea, la API y la base de datos pueden seguir avanzando.

### Dinámica de Reunión Dominical (Cada Domingo, 19:00 - 19:45)
1. **Revisión de entregables del fin de semana (15 min)**: Comprobar en directo sobre `desarrollo` que los commits y PRs de la semana funcionan y compilan.
2. **Cierre e integración (10 min)**: Resolver dudas o pequeños conflictos pendientes.
3. **Asignación y explicación explícita de la siguiente semana (20 min)**: Explicar a Sergio y entre nosotros qué archivo exacto se toca, qué debe contener y cómo se prueba antes del viernes.

---

## 2. Cronograma Semanal Detallado (Noviembre - Diciembre 2026)

### Semana 1: Del 2 al 8 de Noviembre de 2026
**Objetivo del Hito**: Cierre definitivo de datos semilla/lotes e inicialización del Backend Java con JDBC.

- **Ivanna**:
  - Inicializar proyecto Maven en `backend/` con Java 17/21 y dependencias (driver PostgreSQL, HikariCP, Spring Web, BCrypt).
  - Implementar la clase de configuración del pool de conexiones `DatabaseConfig.java` leyendo de `.env` (puerto `5433`).
  - Modelo `Usuario` y `UsuarioDAO` (búsqueda por email y verificación de contraseña con JDBC puro).
- **Mateo**:
  - Limpiar montaje de Docker en `compose.yaml` (usando `database/seed.ps1` en lugar de `init.sql`).
  - Modelo `Activo`, `Proveedor` y sus clases DAO (`ActivoDAO`, `ProveedorDAO`) con JDBC (`PreparedStatement`).
  - Endpoint de prueba `GET /api/v1/health` y `GET /api/v1/activos`.
- **Sergio**:
  - Validar y formatear los lotes JSON en `data/valid/` (3 archivos: activos, proveedores, vulnerabilidades) y `data/invalid/` (casos de prueba con CVSS fuera de rango).
  - Redactar en `docs/api/json-import-format.md` la especificación de campos de cada JSON (tipos, campos obligatorios y valores permitidos).
- **Entregable Fin de Semana (Domingo 8 de Noviembre)**:
  - Proyecto Java compila con `mvn compile`.
  - Conexión a PostgreSQL en Docker verificada con HikariCP.
  - Endpoint `GET /api/v1/activos` devuelve datos reales de la BD en JSON.
  - Documentación de JSONs lista en `docs/api/`.

---

### Semana 2: Del 9 al 15 de Noviembre de 2026
**Objetivo del Hito**: Núcleo del Backend (Vulnerabilidades, CVSS y Hallazgos) y Autenticación básica.

- **Ivanna**:
  - Capa de Seguridad y Roles: Interceptor/Filtro en Java que valida roles (`ADMIN`, `ANALYST`, `VIEWER`) sin tablas de permisos en BD.
  - Controlador de autenticación `POST /api/v1/auth/login` con generación de token o sesión segura.
- **Mateo**:
  - Modelos y DAOs de `Vulnerabilidad` y `Hallazgo` (relación activo-vulnerabilidad).
  - Endpoints REST: `GET /api/v1/vulnerabilidades`, `POST /api/v1/hallazgos`, `GET /api/v1/hallazgos`.
- **Sergio**:
  - Crear suite de pruebas de validación con scripts curl / PowerShell / Postman (o `docs/testing/test-plan-core.md`) probando peticiones válidas e inválidas contra los endpoints.
  - Documentar en `docs/architecture/user-role-model.md` la matriz de permisos Java por rol (qué rol accede a qué URL).
- **Entregable Fin de Semana (Domingo 15 de Noviembre)**:
  - Flujo de Login operativo devolviendo el rol del usuario.
  - CRUD funcional de activos, vulnerabilidades y hallazgos con control de acceso por rol en Java.
  - Documento de pruebas y matriz de seguridad completados.

---

### Semana 3: Del 16 al 22 de Noviembre de 2026
**Objetivo del Hito**: Remediaciones, Evidencias, Proceso Concurrente de Importación JSON.

- **Ivanna**:
  - Servicio de Importación JSON por lotes en Java con soporte de transacciones y concurrencia (`ExecutorService`/hilos) registrando en `importaciones_lote`.
  - Tratamiento seguro de rollback si el JSON contiene errores (probado con `data/invalid/`).
- **Mateo**:
  - Modelo y DAO de `Remediacion`, `Comentario` y `Evidencia`.
  - Lógica de cambio de estados del hallazgo (`ABIERTO` -> `EN_REMEDIACION` -> `RESUELTO`).
  - Servicio de hash SHA-256 para archivos adjuntos y almacenamiento de evidencias.
- **Sergio**:
  - Redacción técnica del módulo de **SGE** (`docs/sge/SGE.md`): Gestión de proveedores TIC, criticidad y contratos de SLA vinculados a activos.
  - Redacción técnica de **Digitalización** (`docs/digitalizacion/DIGITALIZACION.md`): Justificación de la digitalización del seguimiento de vulnerabilidades frente a procesos manuales.
  - Pruebas manuales con los lotes de `data/invalid/` anotando las respuestas de error esperadas.
- **Entregable Fin de Semana (Domingo 22 de Noviembre)**:
  - Importación masiva de JSON funcionando en segundo plano sin bloquear el servidor.
  - Ciclo de remediación completo (crear solución, asociar evidencia con hash y resolver hallazgo).
  - Documentación de SGE y Digitalización integrada en `desarrollo`.

---

### Semana 4: Del 23 al 29 de Noviembre de 2026
**Objetivo del Hito**: Proceso Externo Java, Auditoría JSONL e Inicialización de la Interfaz Web.

- **Ivanna**:
  - Implementación del **Proceso Externo en Java** (`ProcessBuilder`) para generación de informes o chequeos del sistema.
  - Subsistema de logs de auditoría en archivos estructurados locales JSON Lines (`logs/audit-YYYY-MM-DD.jsonl`).
- **Mateo**:
  - Inicializar proyecto Angular/Ionic en `desktop-client/` con TypeScript.
  - Estructurar el cliente web: módulo de autenticación (Login), guardia de rutas por rol (`AuthGuard`) y servicio HTTP base.
- **Sergio**:
  - Maquetación y componentes visuales base en Angular/Ionic: barra de navegación, pie de página, tarjetas de resumen y pantalla de Login.
  - Redacción del módulo de **Sostenibilidad** (`docs/sostenibilidad/SOSTENIBILIDAD.md`): Eficiencia energética en software, ciclo de vida seguro de activos TIC y optimización de contenedores.
- **Entregable Fin de Semana (Domingo 29 de Noviembre)**:
  - Backend Java completado al 100 % (REST, JDBC, Concurrencia, Proceso externo, Auditoría).
  - Cliente Angular/Ionic arranca y cuenta con pantalla de login conectada al backend.
  - Entregable de Sostenibilidad completado.

---

### Semana 5: Del 30 de Noviembre al 6 de Diciembre de 2026
**Objetivo del Hito**: Frontend Completo (Dashboard, Vistas de Gestión y Carga de Archivos).

- **Ivanna**:
  - Pantalla y lógica de gestión de Hallazgos y Remediaciones en Angular (formulario de mitigación, subida de evidencias y cambio de estado).
  - Filtros por severidad CVSS y estados en la interfaz.
- **Mateo**:
  - Pantalla de Inventario (Activos, Proveedores y Contratos) con operaciones CRUD conectadas a la API Java.
  - Componente de subida/importación de lotes JSON mostrando barra de progreso o resumen de registros.
- **Sergio**:
  - Pantalla de Dashboard / Resumen: tarjetas con métricas (total activos, vulnerabilidades críticas, hallazgos pendientes).
  - Entregable de **IPE** (`docs/ipe/IPE.md`): Perfiles profesionales de ciberseguridad, prevención y competencias de equipo.
  - Entregable en **Inglés** (`docs/english/ENGLISH.md`): Technical summary y glosario de términos CVSS/ciberseguridad.
- **Entregable Fin de Semana (Domingo 6 de Diciembre)**:
  - Aplicación Web totalmente operativa comunicándose con el backend Java.
  - Módulos transversales (IPE, Inglés) listos.
  - Preparación de hito para revisión con PMDM sobre la app Android.

---

### Semana 6: Del 7 al 13 de Diciembre de 2026
**Objetivo del Hito**: App Android (PMDM), Pruebas de Integración y Congelación de Versión `v1.0.0`.

- **Ivanna y Mateo**:
  - Implementación / empaquetado del cliente Android (`android-app/`) según confirmación con el profesor de PMDM (reutilización Capacitor o cliente nativo ligero).
  - Pruebas integradas de extremo a extremo (E2E): Android -> API Java -> PostgreSQL y Web -> API Java -> PostgreSQL.
  - Pull Request final de `desarrollo` hacia `main` y etiquetado de versión `git tag -a v1.0.0`.
- **Sergio**:
  - Guía de usuario final con capturas de pantalla de la aplicación web y móvil (`docs/testing/user-manual.md`).
  - Verificación de la guía de arranque en limpio para el tribunal docente.
- **Entregable Fin de Semana (Domingo 13 de Diciembre)**:
  - Repositorio listo para entrega con rama `main` en `v1.0.0`.
  - Base de datos, API, Web y Android verificados en entornos limpios y sin conexión a internet.
