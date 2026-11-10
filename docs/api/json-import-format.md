# Especificación de Formatos JSON de Importación - VulnFollowUp

Actúa como un contrato de diseño. Aquí especifico la estructura de los ficheros JSON: qué campos existen, cuáles son obligatorios, qué tipo de dato
debe tener cada uno (String, número, array) y qué restricciones de formato deben cumplir (por ejemplo, que el vector CVSS empiece
por un prefijo válido o que la puntuación esté entre 0 y 10).

La aplicación no acepta información a ciegas, sino que valida estrictamente los datos antes de permitir su inserción.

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

- **Válidos (`data/valid/`)**: `providers.json` (6 registros), `assets.json` (10 registros) y `vulnerabilities_valid.json` (24 registros).
- **Inválidos (`data/invalid/`)**:
  - `vulnerabilities_malformed_syntax.json`: Error sintáctico JSON (HTTP 400).
  - `vulnerabilities_invalid_rollback.json`: Incoherencias CVSS y valores fuera de rango para probar el Rollback.
