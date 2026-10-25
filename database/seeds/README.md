# Datos Semilla (`database/seeds/`)

## Propósito
Contendrá scripts SQL con **datos sintéticos de prueba** para poblar la base de datos local de desarrollo tras aplicar las migraciones de `database/migrations/`.

## Convención de Nomenclatura
```text
S<numero_secuencial>__<descripcion_en_snake_case>.sql
```

Ejemplos:
- `S001__seed_roles_and_synthetic_users.sql`
- `S002__seed_synthetic_assets_and_suppliers.sql`
- `S003__seed_synthetic_vulnerabilities_and_findings.sql`

## Reglas de Seguridad y Privacidad
1. **Datos 100 % sintéticos**: Queda prohibido incluir nombres reales de personas, correos reales, contraseñas reales o activos de infraestructuras reales.
2. **Idempotencia recomendada**: Se recomienda emplear `INSERT ... ON CONFLICT DO NOTHING` para permitir reejecutar las semillas sin errores de duplicidad.
3. **Hashes de prueba**: Las cuentas de prueba para los roles `ADMIN`, `ANALYST` y `VIEWER` usarán hashes generados para entornos de desarrollo documentados, nunca contraseñas personales reutilizadas.
