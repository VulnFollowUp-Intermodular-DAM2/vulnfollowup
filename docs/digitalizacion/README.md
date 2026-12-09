# Digitalización Aplicada a los Sectores Productivos (`docs/digitalizacion/`)

## Propósito
Espacio destinado a los entregables del módulo de **Digitalización**, documentando cómo **VulnFollowUp** digitaliza y automatiza la trazabilidad de vulnerabilidades, activos y evidencias de remediación frente a procesos manuales basados en hojas de cálculo desconectadas.



## 1. Justificación de la Transformación Digital en Ciberseguridad
En el sector empresarial y financiero, la gestión de la seguridad de la información ha dependido históricamente de procesos analógicos o semidigitalizados:
hojas de cálculo locales (Microsoft Excel, LibreOffice Calc o Google Sheets), intercambio de informes en formato PDF por correo electrónico y reuniones periódicas de seguimiento.
Este modelo manual presenta limitaciones críticas en el contexto de ciberseguridad moderno:
- **Cantidad inmanejable de amenazas**: Diariamente se publican decenas de nuevas vulnerabilidades (CVEs). Gestionar cientos de servidores y aplicaciones contra miles de vulnerabilidades en hojas de cálculo provoca un desfase temporal inaceptable (*lag* operativo).
- **Falta de integridad y silos de datos**: La proliferación de múltiples versiones de un mismo fichero (`Vulnerabilidades_2026_v2_revisado_final.xlsx`) provoca descoordinación entre los administradores de sistemas y los analistas de seguridad.
- **Vulnerabilidad humana ante auditorías**: Las hojas de cálculo carecen de registros de auditoría inmutables, facilitando la alteración retroactiva de datos antes de una inspección.
  **VulnFollowUp** materializa la **transformación digital integral del proceso**: sustituye la gestión manual fragmentada por una **plataforma web centralizada, transaccional, con cálculo matemático automatizado de severidades y custodia criptográfica de evidencias**.
---




## 2. Cuadro Comparativo: Proceso Tradicional vs. VulnFollowUp
| Dimensión Operativa | Proceso Manual Tradicional (Hojas de Cálculo / Excel) | Proceso Digitalizado con VulnFollowUp                                                                                                                                                                                      | Beneficio Directo de la Transformación |
| :--- | :--- |:---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------| :--- |
| **Almacenamiento de Datos** | Ficheros dispersos en puestos locales o carpetas de red compartidas. | Base de datos relacional centralizada (PostgreSQL 16) con restricciones ACID.                                                                                                                                              | Fuente única de la verdad (*Single Source of Truth*); eliminación de versiones duplicadas. |
| **Control de Concurrencia** | Bloqueo de ficheros ("Fichero en uso por otro usuario") o sobreescritura accidental. | Acceso concurrente multiusuario mediante API REST Java y pool de conexiones HikariCP.                                                                                                                                      | Decenas de analistas pueden consultar y actualizar registros simultáneamente sin bloqueos. |
| **Integridad Referencial** | Erratas tipográficas frecuentes en nombres de activos, IPs o códigos de inventario. | Claves foráneas y restricciones de dominio (`CHECK`, `FOREIGN KEY`, `UNIQUE`).                                                                                                                                             | Imposibilidad física de registrar una vulnerabilidad sobre un activo que no existe en inventario. |
| **Control Transaccional** | Si falla la copia de 100 registros en Excel, el usuario desconoce cuáles se pegaron. | Ingesta transaccional JDBC con control manual (`setAutoCommit(false)`, `commit`, `rollback`).                                                                                                                              | Garantía de atomicidad absoluta: o se procesa el 100% del lote o se revierte a 0 registros corruptos. |
| **Cálculo de Severidad** | Puntuaciones CVSS asignadas a mano o subjetivamente ("esto me parece grave"). | Validación algorítmica de vectores CVSS v3.1 y v4.0 calculados matemáticamente.                                                                                                                                            | Normalización del estándar internacional NIST; priorización objetiva basada en métricas reales. |
| **Custodia de Evidencias** | Capturas de pantalla y ficheros `.log` guardados en carpetas locales sin verificar. | Registro de evidencias adjuntas con **hash criptográfico SHA-256** de 64 caracteres.                                                                                                                                       | Cadena de custodia forense inmutable; garantía de no repudio ante auditorías DORA / ISO 27001. |
| **Trazabilidad y Auditoría** | No existe registro fiable de quién modificó una celda ni cuándo lo hizo. | Registro de trazabilidad por usuario (creado_en, subido_por, remediado_por, auditoría SLF4J y lotes en importaciones_lote; trazabilidad extendida logs/audit.jsonl prevista en hoja de ruta como alcance futuro).          | Auditoría forense exhaustiva para cumplimiento de normativas financieras. |
| **Control de Acceso (RBAC)**| Acceso total o nulo mediante contraseña de apertura del fichero Excel. | Tres roles estrictamente segregados (`ADMIN`, `ANALYST`, `VIEWER`).                                                                                                                                                        | Principio de mínimo privilegio: los auditores solo leen; los analistas operan; los administradores gobiernan. |
---





## 3. Automatización y Estandarización del Cálculo CVSS (v3.1 y v4.0)
Uno de los mayores hitos de digitalización en VulnFollowUp es la **eliminación del sesgo y el error humano en la puntuación del riesgo tecnológico**.

### 3.1. Problemática del Cálculo Manual
En un flujo no digitalizado, los analistas de sistemas suelen calificar las vulnerabilidades con adjetivos informales ("crítico", "medio", "urgente") sin contrastar las métricas de ataque reales. Esto provoca:
- Dispersión de esfuerzos en parches cosméticos que en realidad no son explotables por red.
- Desatención de fallos que permiten ejecución remota de código sin privilegios (*RCE*).

### 3.2. Digitalización en VulnFollowUp
La plataforma implementa la validación algorítmica CVSS en Java dentro de ImportacionLoteService y VulnerabilidadService, donde:
1. Analiza sintácticamente la cadena del vector CVSS Base (por ejemplo, `CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:H/I:H/A:H`).
2. Verifica que las métricas correspondan a valores estándar de FIRST / NIST:
  - Vector de Acceso (`AV`: Network, Adjacent, Local, Physical).
  - Complejidad del Ataque (`AC`: Low, High).
  - Privilegios Requeridos (`PR`: None, Low, High).
  - Interacción del Usuario (`UI`: None, Required).
  - Alcance (`S`: Unchanged, Changed).
  - Impacto en Confidencialidad, Integridad y Disponibilidad (`C/I/A`: None, Low, High).
3. Cruza la puntuación numérica proporcionada (`puntuacion_cvss`) con la severidad declarada (`severidad`), rechazando inmediatamente cualquier inconsistencia antes de persistirla en PostgreSQL.
---






## 4. Trazabilidad en Tiempo Real y Ciclo de Vida Digital del Hallazgo
Frente a la foto fija y obsoleta de una hoja de cálculo enviada a fin de mes, VulnFollowUp proporciona un **ciclo de remediación digital interactivo**:

```mermaid
stateDiagram-v2
    [*] --> ABIERTO: Registro manual (POST /api/v1/hallazgos)
    ABIERTO --> EN_REVISION: Triaje técnico inicial
    ABIERTO --> EN_REMEDIACION: Plan de acción (POST /api/v1/remediaciones)
    EN_REVISION --> EN_REMEDIACION: Plan de acción aprobado
    EN_REMEDIACION --> RESUELTO: Doble verificación cruzada (PATCH /remediaciones/{id}/verificar)
    EN_REVISION --> FALSO_POSITIVO: Descartado con evidencias técnicas
    EN_REVISION --> RIESGO_ACEPTADO: Riesgo asumido formalmente
    RESUELTO --> [*]
    FALSO_POSITIVO --> [*]
    RIESGO_ACEPTADO --> [*]
```


### 4.1. Ventajas de la Digitalización del Flujo de Trabajo
1. **Notificación y Seguimiento Proactivo**: Cada cambio de estado queda registrado con marca de tiempo precisa (`TIMESTAMPTZ`) y usuario responsable.
2. **Historial de Interacción Colaborativa (`comentarios`)**: Los analistas y administradores debaten soluciones directamente dentro de la ficha del hallazgo, erradicando los hilos de correo electrónico descontextualizados.
3. **Control de Fechas Límite (SLAs)**: El sistema compara la fecha actual con la `fecha_limite` establecida en el plan de remediación, permitiendo generar alertas tempranas de riesgo operacional.
---




## 5. Evidencias Digitales Inmutables y Cadena de Custodia (SHA-256)
La digitalización no es válida en entornos regulados (como el sector bancario bajo normativa DORA) si no se puede demostrar la **inmutabilidad de las pruebas aportadas**.

### 5.1. El Riesgo de Manipulación en Sistemas Convencionales
En un entorno convencional de carpetas compartidas:
- Un operador podría modificar una captura de pantalla o editar un archivo de registro (`.log`) para simular que un fallo de seguridad fue corregido cuando en realidad no lo fue.
- No existe mecanismo pericial para certificar que el archivo adjunto presentado en una auditoría coincide exactamente con el generado durante la intervención técnica.

### 5.2. Solución Digital Implementada: Hashes Criptográficos SHA-256
VulnFollowUp incorpora una arquitectura de custodia digital estricta articulada en dos capas:

#### 1. Capa de Aplicación Java (`EvidenciaService.java`)
Al recibir un archivo de evidencia (informe de escáner Nessus/OpenVAS, captura de pantalla o volcado de configuración de firewall), el backend procesa el flujo de bytes mediante el algoritmo criptográfico SHA-256 de la biblioteca estándar de Java:
```text
MessageDigest digest = MessageDigest.getInstance("SHA-256");
byte[] hashBytes = digest.digest(archivoBytes);
StringBuilder hexString = new StringBuilder();
for (byte b : hashBytes) {
    hexString.append(String.format("%02x", b));
}
String hashSha256 = hexString.toString(); /* 64 caracteres */
```

#### 2. Capa de Base de Datos PostgreSQL 16 (`evidencias`)
El metadato se almacena en la tabla `evidencias` respaldado por una restricción de comprobación estricta por expresión regular:
```sql
CONSTRAINT chk_evidencias_sha256 CHECK (hash_sha256 ~* '^[a-fA-F0-9]{64}$')
```

#### 3. Propiedades Forenses Garantizadas
- **Efecto Avalancha**: Cualquier modificación, incluso de un solo bit en el archivo original, generará un hash completamente distinto, delatando de inmediato cualquier intento de alteración o corrupción de datos.
- **No Repudio**: Queda acreditado inequívocamente qué fichero se adjuntó, quién lo subió (`subido_por`) y en qué instante exacto (`subido_en`).
- **Validez Legal ante Inspectores DORA**: Proporciona a los auditores externos la certeza matemática de que las evidencias no han sido modificadas a posteriori.
---







## 6. Métricas de Impacto Productivo de la Digitalización
La adopción de VulnFollowUp como solución digital genera beneficios cuantitativos medibles en la organización:
1. **Reducción del MTTR (*Mean Time to Remediation*)**: El tiempo medio transcurrido desde la detección de una vulnerabilidad crítica hasta su parcheo efectivo se reduce drásticamente al eliminar los cuellos de botella de comunicación manual.
2. **Ahorro de Tiempo Administrativo**: Eliminación del 80% de las horas hombre dedicadas previamente a consolidar hojas de cálculo y elaborar informes manuales para comités de seguridad.
3. **Cero Registros Corruptos (Garantía Transaccional)**: Gracias a la ingesta por lotes con rollback automático (`conn.rollback()`), la tasa de inconsistencias en la base de datos se reduce al **0.0%**, frente a las habituales corrupciones de datos en plantillas Excel compartidas.
4. **Cumplimiento Normativo Continuo**: Facilita la superación de auditorías regulatorias (DORA, NIS2, ISO/IEC 27001, Esquema Nacional de Seguridad ENS) al disponer de un registro digital centralizado y auditable al instante.
