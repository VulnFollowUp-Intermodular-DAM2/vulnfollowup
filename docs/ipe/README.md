# Módulo de Itinerario Personal para la Empleabilidad (IPE) — VulnFollowUp

---






## 1. Perfiles Profesionales de Ciberseguridad Vinculados a VulnFollowUp

El diseño de control de acceso basado en roles (**RBAC**) de VulnFollowUp refleja la estructura real de los departamentos de seguridad informática en organizaciones reguladas por **DORA**:

| Rol en VulnFollowUp | Perfil Profesional Equivalente | Responsabilidades Principales en el Mercado Laboral | Tareas que Ejecuta en la Plataforma |
| :---: | :--- | :--- | :--- |
| **`ANALYST`** | **Analista SOC** (*Security Operations Center* / Blue Team) | Monitorización de amenazas, triaje de incidentes, análisis de CVEs, priorización mediante estándar CVSS y coordinación técnica de parches. | Actualización técnica de activos (`PUT`), registro y transición de hallazgos (`POST`/`PATCH`), planes de remediación, doble verificación cruzada, comentarios, subida de evidencias `SHA-256` e informes. |
| **`ADMIN`** | **CISO / Administrador de Seguridad TIC** | Gobierno de la seguridad corporativa, gestión de identidad y accesos (IAM), cumplimiento normativo, homologación de proveedores TIC y revisión de SLAs críticos. | Control total: alta/baja de activos, gestión de proveedores y contratos DORA, registro CVSS, importación masiva JSON, auditoría global e informes ejecutivos. |
| **`VIEWER`** | **Auditor de Cumplimiento DORA** (Auditor Interno / Regulador) | Verificación independiente de controles internos, trazabilidad forense de evidencias y auditoría de resiliencia operativa sin interferir en la operación diaria. | Acceso transversal de **solo lectura** a cuadros de mando, inventario, vulnerabilidades, estado de contratos vencidos e informes descargables (`PDF`/`CSV`). |

---







## 2. Organización del Equipo y Metodología de Trabajo

El proyecto **VulnFollowUp** se desarrolla mediante una estructura de equipo multidisciplinar de **3 integrantes**, simulando un entorno real de ingeniería de software ágil:

### 2.1. Reparto de Roles dentro del Equipo
- **Ivanna (Núcleo Backend, Seguridad y Concurrencia)**: Arquitectura Spring Boot, configuración segura (`HTTPS/TLS 8443`, `XML/XSD`, aislamiento en `secrets/`), autenticación `BCrypt` y RBAC (`SecurityConfig`), ingesta asíncrona con rollback JDBC y motor productor-consumidor de informes concurrentes con `SseEmitter`.
- **Mateo (Persistencia, Dominio y Arquitectura Frontend Base)**: Esquema de persistencia JDBC, DAOs/DTOs/controladores de activos, proveedores, contratos, vulnerabilidades, hallazgos, remediaciones, comentarios y evidencias `SHA-256`, además de la inicialización y servicios tipados de `desktop-client` (Angular/Ionic).
- **Sergio (Calidad/QA, Datos Sintéticos, UI Base y Módulos Transversales)**: Creación de datasets JSON válidos e inválidos (`data/valid/`, `data/invalid/`), documentación técnica de API, casos de uso y RBAC, plan de pruebas reproducibles (`test-plan-core.md`) y redacción integral de los 5 módulos transversales (SGE, Digitalización, Sostenibilidad, IPE e Inglés).


### 2.2. Flujo Operativo y Buenas Prácticas Colaborativas
```text
[ Rama personal: trabajo/<integrante> ]
          |
          |  Commits atómicos (Conventional Commits: feat/fix/docs/test)
          V
[ Pull Request hacia desarrollo ] --> Revisión cruzada entre compañeros
          |
          |  Validación de reglas de higiene (sin secrets/*.txt, *.p12 ni node_modules/)
          V
[ Rama de integración: desarrollo ] --> Entrega de hito hacia main
```
- **Ramas aisladas**: Cada miembro trabaja sobre `trabajo/ivanna`, `trabajo/mateo` y `trabajo/sergio`, evitando colisiones directas.
- **Revisión por pares (*Code & Doc Review*)**: Ningún cambio entra en `desarrollo` sin validación previa de formato, coherencia con PostgreSQL (`V001`–`V004`) y ausencia de secretos expuestos (`repo-hygiene.yml`).

---











## 3. Prevención de Riesgos Laborales (PRL) en Puestos IT y SOC

El desarrollo de software y la operación en centros de seguridad (SOC) conllevan riesgos laborales específicos (ergonómicos y psicosociales) que deben prevenirse conforme a la **Ley 31/1995 de Prevención de Riesgos Laborales** y el **RD 488/1997** sobre pantallas de visualización de datos (PVD):

### 3.1. Riesgos Ergonómicos y Posturales
- **Factores de riesgo**: Jornadas prolongadas frente a monitores, posturas estáticas cervicales/lumbares y movimientos repetitivos de teclado y ratón (síndrome del túnel carpiano y tendinitis).
- **Medidas preventivas aplicadas**:
  - Silla ergonómica regulable con apoyo lumbar y pies completamente apoyados en el suelo o reposapiés.
  - Borde superior de la pantalla a la altura de los ojos y a una distancia mínima de `45–60 cm`, manteniendo el cuello recto.
  - Teclado y ratón alineados con los antebrazos apoyados sobre la mesa en ángulo aproximado de `90°`.


### 3.2. Fatiga Visual y Condiciones Ambientales
- **Factores de riesgo**: Deslumbramientos, reflejos en pantalla, contraste excesivo y parpadeo reducido.
- **Medidas preventivas aplicadas**:
  - Modos oscuros equilibrados en IDEs junto con iluminación ambiental indirecta sin reflejos directos.
  - Regla **20-20-20**: cada `20 minutos`, apartar la vista hacia un punto situado a `6 metros` durante `20 segundos`.
  - Temperatura confortable (`20–24 °C`) y correcta ventilación.


### 3.3. Riesgos Psicosociales en Equipos de Ciberseguridad (Carga Mental y Guardias)
- **Factores de riesgo**: Estrés agudo ante incidentes críticos (`CRITICA` con SLA `< 15 min`), presión por entregas/auditorías DORA e hiperconectividad.
- **Medidas preventivas aplicadas**:
  - **Desconexión digital** (Art. 88 LOPDGDD): respeto a los tiempos de descanso fuera de la jornada acordada.
  - **Automatización para reducir carga cognitiva**: VulnFollowUp automatiza la priorización CVSS, el cálculo de hashes `SHA-256` y las alertas de contratos vencidos.
  - **Pausas activas y rotación**: Descansos de `5–10 minutos` por cada hora frente a pantalla y reparto equitativo de revisiones críticas.

---









## 4. Competencias Profesionales, Personales y Sociales Desarrolladas

1. **Competencias Técnicas (Hard Skills)**:
  - Comprensión integral del ciclo completo de una aplicación empresarial: base de datos relacional (`PostgreSQL 16`), API REST segura (`HTTPS/TLS 8443`, `RBAC`), pruebas funcionales y clientes multiplataforma (`Angular/Ionic` y `Android`).
  - Aplicación práctica de seguridad defensiva desde el diseño (*Security by Design*): validación `XML/XSD`, aislamiento en `secrets/`, prevención SQLi/*Path Traversal* y atomicidad transaccional JDBC.
  - Dominio de **Git** colaborativo (Pull Requests, sincronización sin comandos destructivos y *Conventional Commits*).
2. **Competencias Personales y Sociales (Soft Skills)**:
  - **Comunicación técnica**: Redacción clara e impersonal comprensible tanto por desarrolladores como por auditores.
  - **Ética profesional**: Manejo responsable de credenciales y cadena de custodia de evidencias.
  - **Resolución de problemas**: Alineación ágil tras revisiones cruzadas de código y documentación.
