# Backend (`backend/`)

## Propósito
Servidor de **API REST en Java** para **VulnFollowUp**, encargado de centralizar la lógica de negocio, validaciones, seguridad RBAC, concurrencia, generación de informes y persistencia transaccional sobre **PostgreSQL** (`ADR-001`, `ADR-002`, `ADR-004`).

---

## Arquitectura y Tecnologías
- **Java 25** (`<java.version>25</java.version>`) con DTOs inmutables implementados como Java **`record`** (20 DTOs).
- **Spring Boot 3.5.7 (Web, Security, Validation)**: Exposición de endpoints REST v1, validación declarativa Jakarta (`@Valid`) y control de acceso stateless.
- **Bootstrap Seguro XML/XSD y Secretos Externos**: [`XMLEnvironmentPostProcessor`](src/main/java/com/vulnfollowup/backend/config/bootstrap/XMLEnvironmentPostProcessor.java) (registrado en `META-INF/spring.factories`) y [`XMLConfigurationLoader`](src/main/java/com/vulnfollowup/backend/config/bootstrap/XMLConfigurationLoader.java) validan `../infra-config/infraestructura.xml` contra `infraestructura.xsd` con protección **anti-XXE**, leen contraseñas desde `../secrets/` y configuran **HTTPS/TLS en el puerto `8443`** (`keystore/localhost.p12`, PKCS#12). Se puede sobrescribir la ruta con `VULNFOLLOWUP_INFRA_CONFIG`.
- **Principio de Capas Cerradas**: Ningún `@RestController` invoca ni conoce la capa DAO ni las entidades de persistencia:
  $$\text{HTTPS / JSON} \longrightarrow \text{controller/} \longrightarrow \text{dto/ (record)} \longrightarrow \text{servicio/} \longrightarrow \text{dao/ (JDBC)} \longrightarrow \text{PostgreSQL}$$
- **Persistencia con JDBC Puro, Patrón DAO y HikariCP (`ADR-004`)**: Sin ORM/JPA; `DataSourceConfig` y `DbProperties` (`@Validated` con `toString()` enmascarado) exponen un bean `javax.sql.DataSource` respaldado por **HikariCP** e inyectado por constructor. Todas las consultas usan `PreparedStatement` y `try-with-resources` sobre el driver oficial de PostgreSQL (`42.7.14`).
- **Seguridad OWASP y RBAC Stateless (`ADR-002`)**:
  - `SecurityConfig` configura sesiones `STATELESS`, autenticación **HTTP Basic** contra PostgreSQL (`CustomUserDetailsService`), `BCryptPasswordEncoder(12)` de Spring Security, política CORS parametrizada (`app.cors.allowed-origins`) y cierre por defecto (`anyRequest().denyAll()`).
  - `SecurityContextHelper` resuelve la identidad real desde `SecurityContextHolder` para evitar suplantación de usuario en comentarios, evidencias, importaciones, informes y doble verificación.
  - Límites multipart configurados en `application.properties` (`10MB` por archivo/petición como protección DoS), prevención de **Path Traversal** y huella **SHA-256** en evidencias, y protección **anti-CSV Injection (CWE-1236)** en exportaciones CSV.
- **Concurrencia y Transacciones Explícitas**:
  - **Importación masiva JSON**: pool `importacionExecutor` (`AsyncConfig`) con validación sintáctica previa (RFC 8259) y transacciones JDBC manuales *todo o nada* (`setAutoCommit(false)` / `commit` / `rollback`).
  - **Motor de informes PDF/CSV**: patrón Productor–Consumidor en `InformeService` con `ArrayBlockingQueue(5)` (`429 Too Many Requests` al saturarse), hilo dedicado `Hilo-Despachador`, `ThreadPoolExecutor` (2 workers + cola interna de 2 + `CallerRunsPolicy`), `ConcurrentHashMap` con `record` inmutable y `compute`, contadores `AtomicInteger`, **OpenPDF 2.0.3** y notificaciones *push* por **SSE** (`SseEmitter`, evento `informe-listo`).
- **Logging y Pruebas**: Logback / SLF4J y suite automatizada con **JUnit 5, Mockito y MockMvc**.

---

## Estructura de Paquetes
```text
backend/
├── pom.xml
├── src/
│   ├── main/
│   │   ├── java/com/vulnfollowup/backend/
│   │   │   ├── VulnFollowUpApplication.java
│   │   │   ├── config/
│   │   │   │   ├── AsyncConfig.java
│   │   │   │   ├── CustomUserDetailsService.java
│   │   │   │   ├── DataSourceConfig.java
│   │   │   │   ├── DbProperties.java
│   │   │   │   ├── SecurityConfig.java
│   │   │   │   ├── SecurityContextHelper.java
│   │   │   │   └── bootstrap/
│   │   │   │       ├── XMLEnvironmentPostProcessor.java
│   │   │   │       └── XMLConfigurationLoader.java
│   │   │   ├── controller/   # 12 controladores REST v1
│   │   │   ├── dto/          # 20 Java 25 records inmutables
│   │   │   ├── servicio/     # 12 servicios (negocio, transacciones, concurrencia, health)
│   │   │   ├── dao/          # 10 interfaces DAO + 10 implementaciones JDBC
│   │   │   └── modelo/       # 10 entidades de dominio/persistencia
│   │   └── resources/
│   │       ├── application.properties
│   │       └── META-INF/spring.factories
│   └── test/java/com/vulnfollowup/backend/
│       ├── PostgresTestSupport.java
│       ├── ContratoActivoProveedorIntegrationTest.java
│       ├── InformeServiceConcurrencyTest.java
│       ├── RemediacionYEvidenciaServiceTest.java
│       ├── SecurityRbacMockMvcTest.java
│       └── TransaccionRollbackJdbcTest.java
└── tests/                    # Suite Postman/Newman (colección, entorno y evidencia)
```

---

## Requisitos Previos (desde la raíz del repositorio)
1. Crear los archivos de secretos locales a partir de las plantillas (ver [`../secrets/SECRETS.md`](../secrets/SECRETS.md)):
   ```powershell
   Copy-Item secrets\db_password.txt.example secrets\db_password.txt
   Copy-Item secrets\ssl_keystore_password.txt.example secrets\ssl_keystore_password.txt
   ```
   Edita ambos `.txt` con tus contraseñas locales en una sola línea UTF-8 (`ssl_keystore_password.txt` requiere mínimo 6 caracteres).
2. Generar el keystore TLS local (`keystore/localhost.p12`):
   ```powershell
   .\scripts\generar-certificado-dev.ps1
   ```
   *(En Linux/macOS: `./scripts/generar-certificado-dev.sh`)*
3. Levantar PostgreSQL 16.8 en Docker y sembrar los datos de prueba:
   ```powershell
   docker compose up -d
   .\database\seed.ps1
   ```
4. Verificar que [`../infra-config/infraestructura.xml`](../infra-config/infraestructura.xml) coincide con tu entorno (por defecto puerto servidor `8443` con SSL activo y PostgreSQL en `127.0.0.1:5433` / `vulnfollowup_dev`).

---

## Compilación, Ejecución y Pruebas

### 1. Compilar y ejecutar pruebas JUnit 5
```powershell
cd backend
mvn clean test
```
> Las pruebas unitarias, de concurrencia y `SecurityRbacMockMvcTest` corren sin Docker; las pruebas reales contra PostgreSQL en `ContratoActivoProveedorIntegrationTest` y `TransaccionRollbackJdbcTest` usan `Assumptions` y se ejecutan automáticamente si el contenedor Docker está levantado y sembrado.

### 2. Arrancar la API REST localmente

**Opción A (Spring Boot Maven Plugin):**
```powershell
cd backend
mvn spring-boot:run
```

**Opción B (JAR ejecutable empaquetado):**
```powershell
cd backend
mvn package -DskipTests
java -jar target/backend-1.0.0-SNAPSHOT.jar
```

El servidor quedará a la escucha en **`https://127.0.0.1:8443`** (HTTPS obligatorio según `infra-config/infraestructura.xml`).

---

## Seguridad y Matriz RBAC (`SecurityConfig`)

- **Canales públicos**: `GET /api/v1/health`, `POST /api/v1/auth/login` y `/error`.
- **Autenticación en rutas protegidas**: **HTTP Basic stateless** usando `email` + `password` de `usuarios` (las cuentas de prueba están en [`../database/seeds/DATABASE-SEEDS.md`](../database/seeds/DATABASE-SEEDS.md)). Credenciales ausentes, incorrectas o cuentas inactivas devuelven `401 Unauthorized`.
- **Perfiles (`roles`)**: `ADMIN`, `ANALYST`, `VIEWER`. Cualquier ruta o verbo HTTP no declarado explícitamente es bloqueado con `403 Forbidden` (`anyRequest().denyAll()`).

| Recurso | `VIEWER` | `ANALYST` | `ADMIN` |
| :--- | :---: | :---: | :---: |
| `GET /api/v1/**` (lecturas, métricas, descargas, SSE) | ✅ | ✅ | ✅ |
| `POST/PUT/DELETE` en `/proveedores` y `/contratos` | ❌ | ❌ | ✅ |
| `POST/DELETE` en `/activos`; `POST` en `/vulnerabilidades` e `/importaciones` | ❌ | ❌ | ✅ |
| `PUT /api/v1/activos/**` | ❌ | ✅ | ✅ |
| `POST/PATCH` en `/hallazgos`, `/remediaciones`, `/comentarios`, `/evidencias`, `/informes` | ❌ | ✅ | ✅ |

---

## Endpoints REST v1 Disponibles

### 0. Estado del Servicio (`HealthController`) y Autenticación (`AuthController`)
- `GET /api/v1/health` *(Público)*: Verifica la conectividad JDBC (`conn.isValid(2)`) sin exponer stacktraces internos. Devuelve `HealthResponseDto` con `200 OK` (`status="UP"`, `database="CONNECTED"`) o `503 Service Unavailable` (`status="DEGRADED"`).
- `POST /api/v1/auth/login` *(Público)*: Recibe `LoginRequestDto` (`email`, `password` validados con Jakarta), verifica el hash BCrypt (coste 12) y que la cuenta esté activa. Devuelve `200 OK` con `UsuarioResponseDto` (`id`, `nombreUsuario`, `email`, `activo`, `rol`), `401` o `400`.

### 1. Catálogo de Activos (`/api/v1/activos`)
- `GET /api/v1/activos` (filtro opcional `?criticidad=BAJA|MEDIA|ALTA|CRITICA`) -> `200 OK` (`List<ActivoDto>`).
- `GET /api/v1/activos/{id}` -> `200 OK` o `404 Not Found`.
- `POST /api/v1/activos` *(ADMIN)* -> Valida dominio (`tipoActivo`, `criticidad`), IP literal IPv4/IPv6 (`InetAddress.ofLiteral`), unicidad de `codigoInventario` (`409`) y coherencia de FKs (`responsableId`, `proveedorId`, `contratoId`). `201 Created`.
- `PUT /api/v1/activos/{id}` *(ADMIN, ANALYST)* -> `200 OK`, `400`, `404`, `409`.
- `DELETE /api/v1/activos/{id}` *(ADMIN)* -> Baja lógica (`activo = FALSE`) para preservar trazabilidad de hallazgos (`204 No Content`).

### 2. Proveedores TIC (`/api/v1/proveedores`) y Contratos DORA (`/api/v1/contratos`)
- `GET /api/v1/proveedores`, `GET /api/v1/proveedores/{id}`, `POST` *(ADMIN)*, `PUT /{id}` *(ADMIN)*, `DELETE /{id}` *(ADMIN, baja lógica `204`)*. Valida email, criticidad y unicidad de `nombre` y `cifNif` (`409`).
- `GET /api/v1/contratos` (opcional `?proveedorId=`), `GET /api/v1/contratos/{id}`, `GET /api/v1/contratos/proveedor/{proveedorId}` -> `ContratoResponseDto` enriquecido con `proveedorNombre` y `estadoDora` (`VENCIDO`, `PROXIMO_A_VENCER`, `VIGENTE`, `INACTIVO`).
- `GET /api/v1/contratos/alertas-dora` (parámetros opcionales `?dias=30&fechaCorte=YYYY-MM-DD`) -> Devuelve contratos activos vencidos o próximos a vencer según reglas SGE/DORA.
- `POST /api/v1/contratos`, `PUT /api/v1/contratos/{id}`, `DELETE /api/v1/contratos/{id}` *(ADMIN)* -> Valida proveedor (`404`), `fechaFin >= fechaInicio` (`400`), unicidad de `codigoReferencia` (`409`) y baja lógica (`204`).

### 3. Catálogo de Vulnerabilidades (`/api/v1/vulnerabilidades`) y Hallazgos (`/api/v1/hallazgos`)
- `GET /api/v1/vulnerabilidades`, `GET /api/v1/vulnerabilidades/{id}`, `POST` *(ADMIN)* -> Valida rango CVSS `[0.0 - 10.0]`, severidad (`INFORMATIVA`, `BAJA`, `MEDIA`, `ALTA`, `CRITICA`) y unicidad de `cveId` (`409`).
- `GET /api/v1/hallazgos` (opcional `?estado=`), `GET /api/v1/hallazgos/{id}`, `GET /api/v1/hallazgos/activo/{activoId}` -> Devuelve `HallazgoResponseDto` enriquecido con `activoNombre` y `vulnerabilidadCve`.
- `POST /api/v1/hallazgos` *(ADMIN, ANALYST)* -> Verifica existencia de activo y vulnerabilidad (`404`), unicidad del par `(activoId, vulnerabilidadId)` (`409`) y prioridad/estado válidos (`201`).
- `PATCH /api/v1/hallazgos/{id}/estado` *(ADMIN, ANALYST, vía `?estado=` o JSON body)* -> Ejecuta la transición dentro de una transacción JDBC respetando el grafo de estados permitidos (`409` si es inválida).

### 4. Remediaciones (`/api/v1/remediaciones`), Comentarios (`/api/v1/comentarios`) y Evidencias (`/api/v1/evidencias`)
- `GET /api/v1/remediaciones` (opcional `?hallazgoId=`), `GET /{id}`, `GET /hallazgo/{hallazgoId}`.
- `POST /api/v1/remediaciones` *(ADMIN, ANALYST)* -> Crea el plan de acción (`RemediacionRequestDto`) y transiciona atómicamente el hallazgo de `ABIERTO` o `EN_REVISION` a `EN_REMEDIACION` en la misma transacción JDBC (`201`).
- `PATCH /api/v1/remediaciones/{id}/verificar` *(ADMIN, ANALYST)* -> Doble verificación con **segregación de funciones** (bloquea autoverificación con `409` usando la identidad real del `SecurityContextHolder`) y transiciona el hallazgo a `RESUELTO` en la misma transacción (`rollback` total si el estado del hallazgo no lo permite).
- `GET /api/v1/comentarios` (opcional `?hallazgoId=`), `GET /{id}`, `GET /hallazgo/{hallazgoId}`, `POST /api/v1/comentarios` *(ADMIN, ANALYST)*.
- `GET /api/v1/evidencias` (opcional `?hallazgoId=` o `?remediacionId=`), `GET /{id}`, `GET /hallazgo/{hallazgoId}`, `GET /remediacion/{remediacionId}`.
- `POST /api/v1/evidencias` *(ADMIN, ANALYST)* -> Registra evidencia JSON (`contenidoBase64`, `contenidoTexto` o metadatos) calculando la huella **SHA-256** (64 hex) y saneando rutas.
- `POST /api/v1/evidencias/upload` *(ADMIN, ANALYST, `multipart/form-data` con `archivo`, `hallazgoId`, opcional `remediacionId`)* -> Calcula SHA-256 real sobre los bytes y almacena el fichero en `uploads/evidencias/YYYY/MM/` previniendo Path Traversal (`201`).

### 5. Importación Masiva JSON (`/api/v1/importaciones`) e Informes Concurrentes (`/api/v1/informes`)
- `POST /api/v1/importaciones/vulnerabilidades` *(ADMIN, `multipart/form-data` parámetro `file`)* -> Valida sintaxis JSON (RFC 8259, `400` inmediato si está corrupto), registra lote `EN_PROCESO` y responde `202 Accepted` (`ImportacionLoteResponseDto`). En segundo plano (`importacionExecutor`) valida CVSS `3.1`/`4.0` y ejecuta `upsert` en transacción JDBC *todo o nada* (`COMPLETADO` o `FALLIDO` tras `rollback`).
- `GET /api/v1/importaciones`, `GET /api/v1/importaciones/{id}` -> Consulta el historial y resultado de los lotes.
- `POST /api/v1/informes` *(ADMIN, ANALYST, body opcional `InformeRequestDto`: `formato` `PDF`|`CSV`, `estadoHallazgo`, `severidad`, `titulo`)* -> Encola en `ArrayBlockingQueue(5)` y responde `202 Accepted` con `InformeEstadoDto`, o `429 Too Many Requests` si la cola está saturada.
- `GET /api/v1/informes/metricas` -> Métricas concurrentes en tiempo real (`InformeMetricasDto`).
- `GET /api/v1/informes/{id}` -> Estado actual del informe (`EN_COLA`, `GENERANDO`, `COMPLETADO`, `FALLIDO`).
- `GET /api/v1/informes/{id}/eventos` -> Stream **SSE** (`text/event-stream`) que emite el evento `informe-listo` al concluir.
- `GET /api/v1/informes/{id}/descargar` -> Descarga el PDF (OpenPDF) o CSV (protegido contra CSV/Formula Injection CWE-1236) o devuelve `409 Conflict` si aún no está listo.

---

## Pruebas Rápidas desde Consola (HTTPS `8443` + HTTP Basic)

> Como el certificado de desarrollo (`keystore/localhost.p12`) es autofirmado, usa `-k` en `curl.exe` o `-SkipCertificateCheck` en **PowerShell 7+** (Windows PowerShell 5.1 no soporta `-SkipCertificateCheck`, por lo que `curl.exe` funciona directamente en todas las versiones de Windows).

```powershell
# 1. Comprobar salud del servicio (público)
curl.exe -k https://127.0.0.1:8443/api/v1/health

# 2. Login de prueba (público)
curl.exe -k -X POST https://127.0.0.1:8443/api/v1/auth/login `
  -H "Content-Type: application/json" `
  -d "{\"email\":\"admin@vulnfollowup.local\",\"password\":\"Admin#Vuln2026!\"}"

# 3. Consultar activos y alertas DORA con HTTP Basic (ADMIN)
curl.exe -k -u "admin@vulnfollowup.local:Admin#Vuln2026!" https://127.0.0.1:8443/api/v1/activos
curl.exe -k -u "admin@vulnfollowup.local:Admin#Vuln2026!" "https://127.0.0.1:8443/api/v1/contratos/alertas-dora?dias=30"

# 4. Importar lote JSON válido (ADMIN) desde la raíz del repo
curl.exe -k -u "admin@vulnfollowup.local:Admin#Vuln2026!" `
  -F "file=@data/valid/vulnerabilities_valid.json" `
  https://127.0.0.1:8443/api/v1/importaciones/vulnerabilidades

# 5. Solicitar informe PDF concurrente (ANALYST o ADMIN)
curl.exe -k -u "analyst@vulnfollowup.local:Analyst#Vuln2026!" `
  -X POST https://127.0.0.1:8443/api/v1/informes `
  -H "Content-Type: application/json" `
  -d "{\"formato\":\"PDF\",\"severidad\":\"CRITICA\"}"
```
