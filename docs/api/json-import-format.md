# Especificación de Formatos JSON de Importación - VulnFollowUp

Este documento define el contrato técnico de los ficheros JSON de entrada de **VulnFollowUp**: estructura de campos obligatorios y opcionales, tipos esperados (`string`, `number`, `boolean`, `array`) y restricciones de formato y validación semántica (por ejemplo, coherencia de versión y vector CVSS o rango numérico `[0.0, 10.0]`).

El backend valida estrictamente sintaxis y reglas de negocio antes de confirmar cualquier cambio en PostgreSQL.

---

## 1. Reglas Generales de Ingesta y Validación

1. **Sintaxis**: JSON válido según RFC 8259. Errores sintácticos devuelven `HTTP 400 Bad Request` sin tocar la base de datos.
2. **Nombres de campos**: Siempre en minúsculas y `snake_case`.
3. **Atomicidad (Rollback)**: Política de *todo o nada*. Si un solo registro del lote falla, se ejecuta `ROLLBACK` y la base de datos queda sin cambios.

---

## 2. Entidad Proveedores y Contratos (`providers.json`)

### Proveedor
| Campo | Tipo | Obligatorio | Restricciones / Formato |
| :--- | :--- | :---: | :--- |
| `nombre` | `string` | **Sí** | Máx. 100 caracteres, único, no vacío. |
| `cif_nif` | `string` | **Sí** | Máx. 20 caracteres, único, formato fiscal válido. |
| `email_contacto` | `string` | No | Máx. 120 caracteres, formato email válido (RFC 5322). |
| `telefono_contacto` | `string` | No | Máx. 25 caracteres. |
| `criticidad` | `string` | **Sí** | Valores permitidos: `['BAJA', 'MEDIA', 'ALTA', 'CRITICA']`. |
| `activo` | `boolean` | **Sí** | `true` o `false` (por defecto `true`). |
| `contratos` | `array` | No | Lista de objetos contrato asociados. |

### Contrato (`contratos[]`)
| Campo | Tipo | Obligatorio | Restricciones / Formato |
| :--- | :--- | :---: | :--- |
| `codigo_referencia` | `string` | **Sí** | Máx. 50 caracteres, único (ej. `CTR-2025-HOST-001`). |
| `descripcion` | `string` | No | Máx. 255 caracteres. |
| `fecha_inicio` | `string` | **Sí** | Formato ISO: `YYYY-MM-DD`. |
| `fecha_fin` | `string` | No | Formato ISO: `YYYY-MM-DD`. Debe ser `>= fecha_inicio`. |
| `nivel_sla` | `string` | No | Máx. 50 caracteres (ej. `24x7 99.95%`). |
| `activo` | `boolean` | **Sí** | `true` o `false`. |

---

## 3. Entidad Activos Tecnológicos (`assets.json`)

| Campo | Tipo | Obligatorio | Restricciones / Formato |
| :--- | :--- | :---: | :--- |
| `nombre` | `string` | **Sí** | Máx. 100 caracteres, no vacío. |
| `codigo_inventario` | `string` | **Sí** | Máx. 50 caracteres, único (ej. `ACT-PAY-001`). |
| `tipo_activo` | `string` | **Sí** | `['SERVIDOR', 'ESTACION_TRABAJO', 'DISPOSITIVO_RED', 'BASE_DATOS', 'APLICACION_WEB', 'SERVICIO_CLOUD', 'OTRO']`. |
| `direccion_ip` | `string` | No | Formato IPv4 o IPv6 válido (tipo `INET` en BBDD). |
| `fqdn` | `string` | No | Formato DNS (ej. `api-pagos.banco.interno`). |
| `ubicacion` | `string` | No | Máx. 100 caracteres. |
| `criticidad` | `string` | **Sí** | `['BAJA', 'MEDIA', 'ALTA', 'CRITICA']`. |
| `responsable` | `string` | No | Nombre de usuario existente en tabla `usuarios`. |
| `proveedor` | `string` | No | Nombre exacto existente en tabla `proveedores`. |
| `contrato_codigo` | `string` | No | Código exacto existente en tabla `contratos`. |
| `activo` | `boolean` | **Sí** | `true` o `false`. |

---

## 4. Entidad Vulnerabilidades y CVSS (`vulnerabilities_valid.json`)

| Campo | Tipo | Obligatorio | Restricciones / Formato |
| :--- | :--- | :---: | :--- |
| `cve_id` | `string` | **Sí** | Único. Formato: `CVE-YYYY-NNNN` o `VFU-XXXX`. |
| `titulo` | `string` | **Sí** | Máx. 200 caracteres, no nulo ni en blanco. |
| `descripcion` | `string` | **Sí** | Texto descriptivo del fallo. |
| `version_cvss` | `string` | **Sí** | `['3.1', '4.0']`. |
| `vector_cvss` | `string` | **Sí** | Cadena de vector válida según el estándar. |
| `puntuacion_cvss` | `number` | **Sí** | Decimal entre `0.0` y `10.0` con un decimal. |
| `severidad` | `string` | **Sí** | `['INFORMATIVA', 'BAJA', 'MEDIA', 'ALTA', 'CRITICA']`. |
| `publicada_en` | `string` | No | Formato ISO: `YYYY-MM-DD`. |

### Reglas de Coherencia CVSS:
- **Versión vs. Vector**:
  - Si `version_cvss = "3.1"` ➔ el vector debe iniciar con `CVSS:3.1/`.
  - Si `version_cvss = "4.0"` ➔ el vector debe iniciar con `CVSS:4.0/`.
- **Puntuación vs. Severidad**:
  - `0.0`: `INFORMATIVA`
  - `0.1` a `3.9`: `BAJA`
  - `4.0` a `6.9`: `MEDIA`
  - `7.0` a `8.9`: `ALTA`
  - `9.0` a `10.0`: `CRITICA`

---

## 5. Datasets de Prueba en el Repositorio

- **Válidos (`data/valid/`)**:
  - `providers.json` (6 registros): Catálogo de proveedores TIC y sus contratos SLA asociados.
  - `assets.json` (10 registros): Inventario de servidores, bases de datos y aplicaciones vinculadas a proveedores.
  - `vulnerabilities_valid.json` (24 registros): Catálogo de vulnerabilidades CVSS v3.1 y v4.0 coherentes.
- **Inválidos (`data/invalid/`)**:
  - `assets_invalid.json` (8 registros): Activos con errores intencionados de nulidad ('null'), bypass con espacios en blanco, formato IP inválido, intento de inyección (XSS/SQLi), código duplicado ('UNIQUE') y clave foránea inexistente.
  - `providers_invalid.json` (6 registros): Proveedores con CIF inválido, desbordamiento de longitud máxima ('VARCHAR'), email sin formato válido, CIF duplicado y contratos con fechas invertidas ('fecha_fin < fecha_inicio').
  - `vulnerabilities_invalid_rollback.json` (10 registros): Lote mixto (4 válidos seguidos de 6 inválidos con incoherencias CVSS, formato CVE falso y notas fuera de rango '0.0 - 10.0') para verificar el 'ROLLBACK' transaccional.
  - `vulnerabilities_malformed_syntax.json`: Archivo con sintaxis JSON rota intencionadamente para verificar el rechazo inmediato ('HTTP 400 Bad Request') antes de tocar PostgreSQL.

---

## 6. Documentación Relacionada
- **Casos de uso y diagramas de flujo:** [`../architecture/use-cases-and-flows.md`](../architecture/use-cases-and-flows.md) (`CU-05` y [`flujo-importacion-json.svg`](../architecture/diagrams/flujo-importacion-json.svg)).
- **Modelo de roles RBAC:** [`../architecture/user-role-model.md`](../architecture/user-role-model.md) (acceso exclusivo `ADMIN` en `POST /api/v1/importaciones/vulnerabilidades`).
- **Suite Postman / Newman:** [`../../backend/tests/BACKEND-TESTS.md`](../../backend/tests/BACKEND-TESTS.md) y [`../testing/test-plan-core.md`](../testing/test-plan-core.md).
