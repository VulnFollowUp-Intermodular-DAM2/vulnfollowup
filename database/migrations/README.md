# Migraciones de Base de Datos (`database/migrations/`)

## Propósito
Almacenará los scripts SQL secuenciales encargados de crear y evolucionar el esquema de PostgreSQL de forma reproducible en los entornos locales de ambos desarrolladores.

## Convención de Nomenclatura
Los archivos SQL implementados siguen el formato secuencial:

```text
V<numero_secuencial>__<descripcion_en_snake_case>.sql
```

Migraciones aplicadas en el repositorio:
- [`V001__create_usuarios_roles.sql`](./V001__create_usuarios_roles.sql): tablas `roles`, `usuarios` y `usuario_rol` con restricciones de correo y roles fijos (`ADMIN`, `ANALYST`, `VIEWER`).
- [`V002__create_activos_proveedores_contratos.sql`](./V002__create_activos_proveedores_contratos.sql): tablas `proveedores`, `contratos` y `activos` con dirección `INET`, criticidad SGE/DORA y coherencia de fechas.
- [`V003__create_vulnerabilidades_cvss_hallazgos.sql`](./V003__create_vulnerabilidades_cvss_hallazgos.sql): tablas `vulnerabilidades` (rango CVSS `[0.0, 10.0]` y severidad) y `hallazgos` con ciclo de vida y unicidad `(activo_id, vulnerabilidad_id)`.
- [`V004__create_remediaciones_comentarios_evidencias_lotes.sql`](./V004__create_remediaciones_comentarios_evidencias_lotes.sql): tablas `remediaciones` (doble verificación), `comentarios`, `evidencias` (huella `SHA-256`) e `importaciones_lote`.

## Diagrama Entidad-Relación Extendido (EER)

El modelo relacional completo de PostgreSQL 16.8 (`12` tablas y `18` relaciones `1:N` / `0..1:N`) está documentado en [`../diagrama-eer.svg`](../diagrama-eer.svg):

> En [`../diagrama-eer.svg`](../diagrama-eer.svg) se han sustituido las patas de gallo por marcadores limpios de origen (`●` obligatorio `1`, `○` opcional `0..1`), insignias direccionales `[N]` en destino y píldoras `verbo (1:N)` / `verbo (0..1:N)`. En el bloque plegable inferior se conserva el código fuente Mermaid equivalente (donde la gramática nativa `erDiagram` emplea conectores `||--o{` / `|o--o{` para enlazar entidades).

![Diagrama Entidad-Relación Extendido (EER) de VulnFollowUp](../diagrama-eer.svg)

<details>
<summary>Código Mermaid EER con verbos de relación (12 tablas, 18 relaciones)</summary>

```mermaid
erDiagram
    ROLES ||--o{ USUARIO_ROL : "asignado_a (1:N)"
    USUARIOS ||--o{ USUARIO_ROL : "tiene (1:N)"
    PROVEEDORES ||--o{ CONTRATOS : "firma (1:N)"
    USUARIOS |o--o{ ACTIVOS : "responsable (0..1:N)"
    PROVEEDORES |o--o{ ACTIVOS : "suministra (0..1:N)"
    CONTRATOS |o--o{ ACTIVOS : "cubre_sla (0..1:N)"
    ACTIVOS ||--o{ HALLAZGOS : "presenta (1:N)"
    VULNERABILIDADES ||--o{ HALLAZGOS : "detectada_en (1:N)"
    USUARIOS |o--o{ HALLAZGOS : "asignado_a (0..1:N)"
    HALLAZGOS ||--o{ REMEDIACIONES : "mitigado_por (1:N)"
    USUARIOS |o--o{ REMEDIACIONES : "remedia (0..1:N)"
    USUARIOS |o--o{ REMEDIACIONES : "verifica (0..1:N)"
    HALLAZGOS ||--o{ COMENTARIOS : "contiene (1:N)"
    USUARIOS |o--o{ COMENTARIOS : "escribe (0..1:N)"
    HALLAZGOS ||--o{ EVIDENCIAS : "acredita (1:N)"
    REMEDIACIONES |o--o{ EVIDENCIAS : "respalda (0..1:N)"
    USUARIOS |o--o{ EVIDENCIAS : "sube (0..1:N)"
    USUARIOS |o--o{ IMPORTACIONES_LOTE : "ejecuta (0..1:N)"
```

</details>

## Reglas de Diseño y Evolución
1. **Esquema consolidado (`V001`–`V004`)**: Las cuatro migraciones construyen el modelo completo de 12 tablas sobre PostgreSQL 16.8, sembrado de forma idempotente mediante [`../seed.sql`](../seed.sql) y [`../seed.ps1`](../seed.ps1).
2. **Modelo de roles (`ADR-002`)**: Los perfiles (`ADMIN`, `ANALYST`, `VIEWER`) se almacenan en `usuarios`, `roles` y `usuario_rol`. **No se crean tablas de permisos granulares**, ya que la autorización RBAC reside en `SecurityConfig` dentro del backend Java.
3. **Inmutabilidad**: Una vez que una migración se ha integrado en `desarrollo`, no se modifica; cualquier evolución posterior del esquema se aplica mediante una nueva migración `V00X__...`.
4. **Independencia del arranque Docker**: Los scripts de inicialización de la imagen oficial de PostgreSQL (`/docker-entrypoint-initdb.d`) solo se ejecutan cuando el volumen se crea por primera vez vacío, por lo que **no sustituyen** este sistema de migraciones controladas.
