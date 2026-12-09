# Sistemas de Gestión Empresarial (`docs/sge/`)

## Propósito
Espacio destinado a la documentación del módulo de **SGE**, incluyendo la relación de **VulnFollowUp** con procesos empresariales: gestión de activos corporativos, proveedores TIC, contratos de mantenimiento/SLA, auditoría e informes de seguimiento.



## 1. Introducción y Enfoque SGE/ERP de VulnFollowUp
En las organizaciones del sector financiero y asegurador, los sistemas tradicionales de planificación de recursos empresariales (**ERP**, *Enterprise Resource Planning*) 
y gestión empresarial (**SGE**) suelen centrarse en la contabilidad, tesorería, facturación y compras. 
Sin embargo, en el entorno digital actual, las organizaciones dependen críticamente de infraestructuras tecnológicas subcontratadas:
plataformas cloud, centros de datos externos, pasarelas de pago y proveedores de software bancario.

**VulnFollowUp** extiende el concepto clásico de SGE/ERP integrando la **gestión de la cadena de suministro tecnológica (Supply Chain TIC)** con la seguridad operativa y el cumplimiento regulatorio europeo:
- No es únicamente una herramienta técnica de escaneo de vulnerabilidades; actúa como un **sistema integral de gobernanza TIC y control de proveedores**.
- Centraliza la relación jurídica y operativa entre **Proveedores TIC**, **Contratos de Servicio**, **Acuerdos de Nivel de Servicio (SLA)** y los **Activos Críticos** sobre los que se sustenta el negocio bancario.
- Automatiza el control de riesgos derivados de terceros exigido por la **Directiva DORA**.


```
-------------------------------------------------------------------------------------
|                             GOBERNANZA SGE / ERP                                  |
|-----------------------------------------------------------------------------------|
|                                                                                   |
|  [ PROVEEDORES TIC ] --(1:N)--> [ CONTRATOS & SLAs ] --(1:N)--> [ ACTIVOS TIC ]   |
|   - CIF / Razón Social          - Fechas vigencia               - IP / Servidores |
|   - Criticidad DORA             - Tiempo respuesta crítico      - Bases de datos  |
|   - Contactos 24x7              - Nivel disponibilidad %        - Pasarelas pago  |
|            |                                                           |          |
|            |-----------------------------------------------------------|          |
|                                  V                                                |
|                   [ IMPACTO DE VULNERABILIDADES & DORA ]                          |
|                   - CVEs asociados al proveedor                                   |
|                   - Incumplimiento de SLAs de parcheo                             |
|                   - Trazabilidad ante auditorías financieras                      |
-------------------------------------------------------------------------------------
```

---



## 2. Marco Regulatorio DORA: Gestión del Riesgo de Terceros TIC
El **Reglamento (UE) 2022/2554 (DORA)**, de obligado cumplimiento para entidades financieras y aseguradoras de la Unión Europea a partir de enero de 2025,
impone requisitos estrictos sobre la dependencia de proveedores externos de servicios de tecnologías de la información y comunicación (TIC).
VulnFollowUp cubre específicamente los requerimientos del **Capítulo V de DORA ("Gestión del riesgo de terceros en el ámbito de las TIC")**:

### 2.1. Artículo 28 — Principios Generales y Registro de Información
- Las entidades financieras deben mantener un **registro de información permanentemente actualizado** sobre todos los acuerdos contractuales relativos al uso de servicios TIC prestados por terceros.
- En VulnFollowUp, este principio se materializa en la tabla relacional `proveedores` y su vínculo obligatorio con `contratos`, impidiendo que existan activos en producción huérfanos de soporte o con proveedores no catalogados.

### 2.2. Artículo 29 — Evaluación Previa y Diligencia Debida
- Exige clasificar a los proveedores en función de si prestan servicios que respaldan **funciones esenciales o críticas** para la entidad.
- VulnFollowUp implementa la restricción relacional `chk_proveedores_criticidad`, clasificando obligatoriamente a cada tercero como `BAJA`, `MEDIA`, `ALTA` o `CRITICA`.

### 2.3. Artículo 30 — Cláusulas Contractuales Clave y Acuerdos SLA
- Los contratos deben estipular con total claridad:
  1. Niveles de servicio cuantitativos y cualitativos (**SLA**).
  2. Plazos máximos de respuesta y resolución ante incidentes de ciberseguridad.
  3. Periodos de vigencia y mecanismos de salida o transición.
- En el sistema, la entidad `contratos` almacena el `nivel_sla`, la vigencia (`fecha_inicio` y `fecha_fin`), y valida mediante la restricción `chk_contratos_fechas` que no existan inconsistencias temporales (`fecha_fin >= fecha_inicio`).
---





## 3. Modelo de Datos y Entidades Empresariales del Módulo SGE
El esquema de base de datos relacional de VulnFollowUp (migración `V002__create_activos_proveedores_contratos.sql`) articula la gestión empresarial mediante tres tablas interconectadas:

### 3.1. Catálogo de Proveedores TIC (`proveedores`)
Almacena el registro maestro de entidades tecnológicas subcontratadas:
- `id SERIAL PRIMARY KEY`: Identificador interno único del proveedor.
- `nombre VARCHAR(100) NOT NULL UNIQUE`: Razón social o denominación comercial de la empresa prestadora.
- `cif_nif VARCHAR(20) NOT NULL UNIQUE`: Identificador fiscal homologado (formato NIF/CIF español o identificador europeo).
- `email_contacto VARCHAR(120)`: Buzón de contacto del equipo de seguridad / SOC del proveedor, validado mediante expresión regular (`chk_proveedores_email`).
- `telefono_contacto VARCHAR(25)`: Línea telefónica directa de guardia o escalado de incidencias.
- `criticidad VARCHAR(10) NOT NULL DEFAULT 'MEDIA'`: Calificación de impacto según DORA (`BAJA`, `MEDIA`, `ALTA`, `CRITICA`).
- `activo BOOLEAN NOT NULL DEFAULT TRUE`: Estado de homologación del proveedor en el ERP.

### 3.2. Gestión de Contratos y Acuerdos de Nivel de Servicio (`contratos`)
Formaliza el marco contractual vigente con cada proveedor:
- `id SERIAL PRIMARY KEY`: Identificador único de contrato.
- `proveedor_id INTEGER NOT NULL REFERENCES proveedores(id)`: Clave foránea con borrado restringido (`ON DELETE RESTRICT`) para impedir la eliminación accidental de un proveedor con contratos en vigor.
- `codigo_referencia VARCHAR(50) NOT NULL UNIQUE`: Identificador contractual de orden de compra (ej. `CTR-2025-CORE-003`).
- `descripcion VARCHAR(255)`: Alcance y servicios contemplados en el contrato.
- `fecha_inicio DATE NOT NULL`: Fecha de entrada en vigor.
- `fecha_fin DATE`: Fecha de vencimiento o revisión periódica obligatoria.
- `nivel_sla VARCHAR(50)`: Especificación textual del acuerdo de servicio (disponibilidad garantizada y tiempos de respuesta).

### 3.3. Vinculación con el Inventario de Activos (`activos`)
Cada activo tecnológico a proteger en VulnFollowUp contiene claves foráneas hacia el catálogo SGE:
- `proveedor_id INTEGER REFERENCES proveedores(id) ON DELETE SET NULL`
- `contrato_id INTEGER REFERENCES contratos(id) ON DELETE SET NULL`
  Esta vinculación garantiza la **trazabilidad bidireccional**:
1. Desde un activo vulnerado (ej. *API de Pagos con CVE-2024-21626*), el sistema identifica de inmediato al proveedor responsable (`HostingSur S.L.`), el contrato aplicable (`CTR-2025-HOST-001`) y el SLA exigible.
2. Desde un contrato a punto de expirar, el sistema lista de inmediato todos los activos tecnológicos que quedarían desprotegidos si no se formaliza la renovación.
---






## 4. Control de SLAs y Tiempos Críticos de Respuesta
En los sistemas de gestión empresarial orientados a ciberseguridad, el parámetro clave de control operativo es el **tiempo de respuesta ante incidentes críticos** (referido funcionalmente como `tiempo_respuesta_critico_horas`; en la migración `V002` de PostgreSQL este compromiso no constituye una columna SQL separada, sino que forma parte del texto descriptivo almacenado en `contratos.nivel_sla`). VulnFollowUp categoriza los acuerdos de servicio según el impacto en el negocio bancario:

| Proveedor TIC | CIF/NIF | Criticidad DORA | Contrato de Referencia | Nivel de SLA y Compromiso Temporal | Tiempo Máximo Respuesta Crítica | Impacto en la Cadena de Valor |
| :--- | :---: | :---: | :---: | :--- | :---: | :--- |
| **PayNet Gateway Services B.V.** | `N-45678901` | **CRITICA** | `CTR-2025-PAYN-004` | 24x7 99.99% Transaccional · RPO 0 / RTO < 5 min | **< 15 minutos** | Procesamiento transaccional de transferencias bancarias, Bizum y pagos SEPA Instant. |
| **CoreBanking Solutions España S.L.** | `B-87654321` | **CRITICA** | `CTR-2025-CORE-003` | 24x7 99.99% Misión Crítica · Soporte L3 motor transaccional | **< 15 minutos** | Motor contable, liquidación de operaciones e integridad de saldos de clientes. |
| **HostingSur S.L.** | `B-98765432` | **ALTA** | `CTR-2025-HOST-001` | 24x7 99.95% Alta Disponibilidad · Infraestructura Tier III | **< 1 hora** | Despliegue cloud de APIs públicas de pagos y servicios móviles. |
| **CloudSecure Iberia S.A.** | `A-12345678` | **ALTA** | `CTR-2024-CSEC-002` | 8x5 Soporte Básico *(Alerta DORA: Contrato caducado)* | **Incumplimiento (SLA vencido)** | Entornos de preproducción y pasarelas de test. Proveedor marcado en riesgo. |
| **Securitas Cyber Defense S.A.** | `A-56789012` | **MEDIA** | `CTR-2025-SCYD-005` | 24x7 SOC Nivel 1 · Monitoreo y filtrado perimetral | **< 4 horas** | Monitorización de eventos y gestión de reglas en cortafuegos perimetrales. |
| **Datacenter Madrid Sur S.A.** | `A-67890123` | **BAJA** | `CTR-2025-DCMS-006` | 24x7 Tier IV · Disponibilidad de instalaciones 99.995% | **< 8 horas** | Coubicación física, climatización redundante y suministro eléctrico ininterrumpido. |



### 4.1. Detección Proactiva de Incumplimientos y Proveedores en Riesgo
El catálogo de datos de prueba (`data/valid/providers.json`) documenta un caso empresarial real de incumplimiento DORA:
- El proveedor **CloudSecure Iberia S.A.** mantiene un contrato (`CTR-2024-CSEC-002`) cuya fecha de vencimiento (`fecha_fin: 2026-02-28`) ha sido rebasada sin renovación formal.
- VulnFollowUp detecta esta anomalía y permite al rol `ADMIN` activar alertas preventivas, clasificando el proveedor como **en riesgo de cumplimiento regulatorio**.

---





## 5. Proceso de Negocio: Gestión del Ciclo de Vida del Proveedor y Vulnerabilidades
El flujo de trabajo empresarial en VulnFollowUp conecta la gestión de compras y contratos con el ciclo de remediación técnica:
```mermaid
sequenceDiagram
    autonumber
    actor Admin as Administrador SGE (ADMIN)
    actor Analista as Analista Seguridad (ANALYST)
    actor Auditor as Auditor DORA (VIEWER)
    participant ERP as Backend VulnFollowUp (API REST)
    participant BD as PostgreSQL 16 (Tablas DORA V002-V004)
    participant Prov as Proveedor TIC Externo

    Note over Admin,BD: 1. Homologación y Alta Contractual (Exclusivo ADMIN)
    Admin->>ERP: POST /api/v1/proveedores (Datos empresa, CIF, Criticidad)
    ERP->>BD: INSERT INTO proveedores
    Admin->>ERP: POST /api/v1/contratos (SLA en nivel_sla, Fechas)
    ERP->>BD: INSERT INTO contratos

    Note over Analista,BD: 2. Detección de Vulnerabilidad e Impacto
    Analista->>ERP: POST /api/v1/hallazgos (Activo afectado + CVE)
    ERP->>BD: INSERT INTO hallazgos (estado = ABIERTO)
    ERP-->>Analista: Alerta: El activo pertenece a Proveedor Crítico (SLA < 15 min)

    Note over Admin,Prov: 3. Plan de Remediación, Evidencia SHA-256 y Doble Verificación
    Analista->>Prov: Notificación de parcheo con requerimiento de SLA contractual
    Prov-->>Analista: Parche aplicado y evidencia remitida
    Analista->>ERP: POST /api/v1/remediaciones (Plan de acción -> Hallazgo pasa a EN_REMEDIACION)
    Analista->>ERP: POST /api/v1/evidencias/upload (Fichero -> Hash SHA-256)
    Admin->>ERP: PATCH /api/v1/remediaciones/{id}/verificar (Segundo usuario autorizado -> Estado RESUELTO)

    Note over Auditor,BD: 4. Supervisión y Auditoría de Cumplimiento (Solo Lectura)
    Auditor->>ERP: GET /api/v1/contratos/alertas-dora?dias=30
    ERP->>BD: SELECT proveedores, contratos (VENCIDO / PROXIMO_A_VENCER)
    ERP-->>Auditor: Informe de Cumplimiento DORA (Solo Lectura)
```
---





## 6. Roles y Responsabilidades sobre el Módulo SGE (Matriz RBAC)
Conforme al modelo de control de acceso definido en `docs/architecture/user-role-model.md`, las operaciones de gestión empresarial se distribuyen de forma estricta:
1. **`ADMIN` (Administrador de Seguridad y Gestión TIC)**:
  - Capacidad exclusiva para dar de alta, modificar y desactivar proveedores y contratos.
  - Responsable de velar por que todos los acuerdos cumplan las directrices legales DORA.
  - Ejecuta procesos de importación masiva de catálogos mediante lotes JSON transaccionales.
2. **`ANALYST` (Analista de Ciberseguridad)**:
  - Vincula los activos del inventario corporativo a sus respectivos proveedores y contratos.
  - Evalúa si una vulnerabilidad detectada vulnera los acuerdos SLA comprometidos por el tercero.
  - Registra evidencias de mitigación y cambia los estados de los hallazgos operativos.
3. **`VIEWER` (Auditor de Cumplimiento DORA / Auditor Interno)**:
  - Perfil de consulta y supervisión con permisos de **solo lectura**.
  - Accede a los informes de dependencia de proveedores, cuadros de mando de criticidad y estado de contratos sin riesgo de alteración accidental o fraudulenta de datos.
---





## 7. Conclusión
La implementación del módulo de SGE en VulnFollowUp aporta a la organización ventajas competitivas y de cumplimiento normativo:
1. **Convergencia entre TI y Gestión Empresarial**: Elimina el aislamiento tradicional entre los departamentos de compras/legal y los equipos de seguridad técnica.
2. **Cumplimiento Automático de DORA (Art. 28-30)**: Proporciona a los auditores e inspectores un registro de información centralizado, estructurado y auditable en tiempo real.
3. **Reducción del Riesgo Operacional**: Permite priorizar la resolución de incidencias en función del impacto real en el negocio y de los compromisos contractuales vigentes.
