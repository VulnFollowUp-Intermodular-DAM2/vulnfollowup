# Migraciones de Base de Datos (`database/migrations/`)

## Propósito
Almacenará los scripts SQL secuenciales encargados de crear y evolucionar el esquema de PostgreSQL de forma reproducible en los entornos locales de ambos desarrolladores.

## Convención de Nomenclatura
Los archivos SQL seguirán el formato:

```text
V<numero_secuencial>__<descripcion_en_snake_case>.sql
```

Ejemplos:
- `V001__create_usuarios_roles.sql`
- `V002__create_activos_proveedores_contratos.sql`
- `V003__create_vulnerabilidades_cvss_hallazgos.sql`
- `V004__create_remediaciones_comentarios_evidencias_auditoria.sql`

## Reglas de Diseño y Evolución
1. **Esquema aún no generado**: En este arranque inicial solo se establece la convención documental; el diseño SQL se abordará en las primeras tareas del equipo.
2. **Modelo de roles**: Los roles (`ADMIN`, `ANALYST`, `VIEWER`) se almacenarán en las tablas `usuarios`, `roles` y `usuario_rol`. **No se crearán tablas de permisos**, ya que las autorizaciones se definen en el backend Java.
3. **Inmutabilidad**: Una vez que una migración se ha integrado en `desarrollo`, no se modifica; cualquier cambio posterior se aplica mediante una nueva migración `V00X__...`.
4. **Independencia del arranque Docker**: Los scripts de inicialización de la imagen oficial de PostgreSQL (`/docker-entrypoint-initdb.d`) solo se ejecutan cuando el volumen se crea por primera vez vacío, por lo que **no sustituyen** este sistema de migraciones controladas.
