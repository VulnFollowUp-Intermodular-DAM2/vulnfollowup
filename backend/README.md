# Backend (`backend/`)

## Propósito
Contendrá el servidor de **API REST en Java** de **VulnFollowUp**, encargado de centralizar toda la lógica de negocio y el acceso a PostgreSQL.

## Alcance Funcional Previsto
- Gestión de usuarios y roles (`ADMIN`, `ANALYST`, `VIEWER`) sobre las tablas `usuarios`, `roles` y `usuario_rol`, aplicando las reglas de autorización en el servidor (sin tablas de permisos).
- Gestión de activos, catálogo de vulnerabilidades, valoraciones CVSS y hallazgos (relación vulnerabilidad–activo).
- Flujo de remediación, comentarios y evidencias.
- Gestión de proveedores TIC y contratos asociados.
- Importación de lotes JSON, registro de auditoría y generación de informes.
- Gestión de concurrencia (hilos) y ejecución controlada de un proceso externo desde Java.

## Estado Actual
Pendiente de inicialización del proyecto Java (Maven/Gradle) y de la decisión definitiva sobre la capa de persistencia (**JDBC** o **JPA**), documentada en [`../docs/architecture/decisions.md`](../docs/architecture/decisions.md).
