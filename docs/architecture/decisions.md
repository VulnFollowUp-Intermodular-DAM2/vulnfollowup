# Registro de Decisiones de Arquitectura (`decisions.md`)

Este documento recoge las decisiones técnicas tomadas (y las pendientes de confirmación) para **VulnFollowUp**.

---

## ADR-001: Arquitectura Centralizada en API REST Java

- **Estado**: Aprobada.
- **Contexto**: El sistema cuenta con un cliente web/escritorio (`desktop-client` en Angular/Ionic con TypeScript), una aplicación Android (`android-app`) y una base de datos relacional PostgreSQL.
- **Decisión**:
  - Toda la lógica de negocio, validación, control de acceso, auditoría, concurrencia y ejecución de procesos externos residirá en el backend Java (`backend/`), expuesto mediante una **API REST**.
  - Ni `desktop-client` ni `android-app` se conectarán directamente a PostgreSQL bajo ningún concepto.
- **Consecuencias**:
  - Se garantiza un único punto de control de seguridad y reglas de negocio.
  - Se evita exponer credenciales o puertos de base de datos a los clientes finales.

---

## ADR-002: Modelo de Usuarios y Roles sin Tablas de Permisos

- **Estado**: Aprobada.
- **Contexto**: El producto requiere gestionar usuarios con tres perfiles de acceso: `ADMIN`, `ANALYST` y `VIEWER`.
- **Decisión**:
  - La base de datos almacenará únicamente las entidades `usuarios`, `roles` y la tabla intermedia `usuario_rol`.
  - **No se crearán tablas de permisos granulares** en PostgreSQL.
  - Las autorizaciones asociadas a cada uno de los tres roles (`ADMIN`, `ANALYST`, `VIEWER`) se definirán y aplicarán inicialmente en la capa de seguridad del backend Java.
- **Consecuencias**:
  - Esquema relacional más limpio y mantenible para el alcance académico del proyecto.
  - Centralización de las reglas de autorización en el código del servidor.

---

## ADR-003: PostgreSQL Local en Docker con Variables Obligatorias

- **Estado**: Aprobada.
- **Contexto**: Ambos integrantes necesitan entornos de base de datos equivalentes y seguros sin depender de un servidor compartido externo durante el desarrollo diario.
- **Decisión**:
  - Utilizar **PostgreSQL 16.8** (`postgres:16.8-bookworm`) en Docker mediante `compose.yaml`.
  - Publicar el puerto exclusivamente en `127.0.0.1`.
  - Persistir datos en el volumen con nombre `vulnfollowup_pgdata` (fuera del repositorio).
  - Exigir variables de entorno desde `.env` sin valores predeterminados inseguros.
  - Mantener la equivalencia entre equipos mediante scripts versionados en `database/migrations/` y `database/seeds/`.

---

## ADR-004: Tecnología de Persistencia en Java (JDBC)

- **Estado**: Aprobada.
- **Contexto**: El backend Java debe persistir y consultar activos, vulnerabilidades, CVSS, hallazgos, remediaciones, proveedores TIC, contratos y registros de auditoría en PostgreSQL.
- **Decisión**:
  - Se utilizará **JDBC estándar** junto con un pool de conexiones de alto rendimiento (**HikariCP**) y el patrón de diseño **DAO (Data Access Object)**.
  - Todas las consultas SQL estarán escritas y controladas explícitamente mediante `PreparedStatement` para garantizar protección absoluta contra inyecciones SQL (*SQL Injection*).
- **Justificación**:
  - Máxima alineación con los contenidos y competencias evaluadas en el módulo de **Acceso a Datos (AD)** de 2º de DAM.
  - Control granular sobre las transacciones, concurrencia y consultas complejas de agregación (por ejemplo, cálculo de severidad CVSS y hallazgos).
  - Mayor transparencia y facilidad de depuración frente a la complejidad de JPA/Hibernate.

---

## ADR-005: Estrategia de la Aplicación Android (`android-app`)

- **Estado**: Pendiente de confirmación con PMDM.
- **Contexto**: El proyecto incluye una aplicación Android que consumirá la misma API REST Java que `desktop-client`.
- **Opciones en evaluación**:
  1. Reutilización o empaquetado móvil del cliente **Angular/Ionic** (Capacitor).
  2. Aplicación nativa Android (Kotlin / Java) independiente en `android-app/` consumiendo la API REST.
- **Decisión provisional**:
  - No duplicar código Angular dentro de `android-app/` hasta confirmar el criterio con el profesorado de **Programación Multimedia y Dispositivos Móviles (PMDM)**.
