# Datos Semilla (`database/seeds/`)

## Propósito
Contiene los scripts SQL con **datos sintéticos de prueba** para poblar la base de datos local de desarrollo en PostgreSQL tras aplicar las migraciones de `database/migrations/`.

## Convención de Nomenclatura
```text
S<numero_secuencial>__<descripcion_en_snake_case>.sql
```

Scripts disponibles:
- [`S001__seed_roles_and_synthetic_users.sql`](./S001__seed_roles_and_synthetic_users.sql): Catálogo de roles del sistema y usuarios de prueba con hash BCrypt.
- [`S002__seed_synthetic_assets_and_suppliers.sql`](./S002__seed_synthetic_assets_and_suppliers.sql): Proveedores TIC financieros (SGE / DORA), contratos con SLAs y catálogo de activos protegidos.
- [`S003__seed_synthetic_vulnerabilities_and_findings.sql`](./S003__seed_synthetic_vulnerabilities_and_findings.sql): Catálogo de vulnerabilidades CVSS y hallazgos en todos los estados del ciclo de remediación.
- [`S004__seed_remediaciones_comentarios_evidencias.sql`](./S004__seed_remediaciones_comentarios_evidencias.sql): Planes de acción, comentarios técnicos, evidencias SHA-256 e historial de importaciones por lote.

También se proporciona el script consolidado maestro [`../seed.sql`](../seed.sql) para inyección directa e idempotente.

---

## Credenciales de Acceso de Prueba (Hashes BCrypt con Salt)

En cumplimiento de la normativa de seguridad de **VulnFollowUp**, **ninguna contraseña se almacena en texto plano**. Todas las cuentas utilizan hashes **BCrypt (coste 12)**:

| Usuario | Correo Electrónico | Contraseña en Texto Plano | Rol Asignado | Hash BCrypt Almacenado |
| :--- | :--- | :--- | :--- | :--- |
| `admin_sec` | `admin@vulnfollowup.local` | `Admin#Vuln2026!` | `ADMIN` | `$2b$12$nNERLuacT2OE2lj3JRRjwedRxPxlGo49FNcNLtb37s7XRO5C86nHi` |
| `analyst_sec` | `analyst@vulnfollowup.local` | `Analyst#Vuln2026!` | `ANALYST` | `$2b$12$kOReptRMxWH4NKyRx8NnVePf74aP8XfT.JcTVWaihe7p8OqKLp.ga` |
| `viewer_sec` | `viewer@vulnfollowup.local` | `Viewer#Vuln2026!` | `VIEWER` | `$2b$12$tI/0OSQE8L66uP.7ciX1NeZvcGYRJsRU6F.efmbKykdMG.w97f3ge` |
| `analyst_ops` | `analyst.ops@vulnfollowup.local` | `Analyst#Ops2026!` | `ANALYST` | `$2b$12$n8rvy6MsERer8Gqk7X8Y1O2296ACaSPbdX8TAD2vqT2rm8E3H4TGm` |
| `admin_backup` | `backup.admin@vulnfollowup.local` | `Admin#Backup2026!` | `ADMIN` | `$2b$12$OT41yLWIiYehMXf.JtG.CeB5wuwRL5XKwk8ZlzIW03ANj2vn0G7vy` |

---

## Proveedores TIC y Reglas de Negocio DORA (SGE)

1. **Caso Obligatorio - HostingSur S.L.**:
   - Criticidad: **ALTA**.
   - Activo vinculado: `API de pagos` (`ACT-PAY-001`).
   - Contrato: `CTR-2025-HOST-001` con fecha de revisión anual en **marzo** (`2027-03-31`).
2. **Caso Obligatorio DORA - Proveedor en Riesgo**:
   - `CloudSecure Iberia S.A.`: Contrato `CTR-2024-CSEC-002` vencido el `2026-02-28`, para validar en el backend y pruebas DORA la detección de contratos caducados.

---

## Ejecución del Sembrado en un Solo Comando

### En PowerShell (Windows):
```powershell
.\database\seed.ps1
```

### En Bash (Linux / macOS):
```bash
./database/seed.sh
```
