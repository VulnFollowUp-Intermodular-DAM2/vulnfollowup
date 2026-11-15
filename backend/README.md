# Backend (`backend/`)

## Propósito
Servidor de **API REST en Java** para **VulnFollowUp**, encargado de centralizar la lógica de negocio, validaciones y la persistencia de datos sobre **PostgreSQL**.

---

## Arquitectura y Tecnologías
- **Java 25**: Entorno de ejecución y compilación estándar del proyecto (Java 25 inamovible).
- **Spring Boot 3.5.7 (Web, Security, Validation)**: Framework para exponer los endpoints REST v1, controladores, validaciones Jakarta y seguridad con Spring Security / BCrypt.
- **Principio de Capas Cerradas**: Separación estricta de responsabilidades donde ningún `@RestController` puede invocar directamente a un `@Repository` / `DAO`:
  $$\text{Petición HTTP (JSON)} \longrightarrow \text{controller/} \longrightarrow \text{dto/} \longrightarrow \text{servicio/} \longrightarrow \text{dao/} \longrightarrow \text{PostgreSQL}$$
- **Persistencia con JDBC Puro y Patrón DAO**: Sin ORM/JPA, utilizando `Connection`, `PreparedStatement` y `ResultSet` con `try-with-resources`.
- **HikariCP (5.1.0)**: Pool de conexiones de alto rendimiento gestionado centralizadamente en `DatabaseConnection`.
- **Dotenv Java (3.0.0)**: Carga desacoplada de credenciales y parámetros de conexión desde el archivo local `.env` (puerto `5433` mapeado por Docker).
- **BCrypt (jbcrypt 0.4)**: Hashing seguro de contraseñas con salt (coste 12).
- **Logback / SLF4J**: Sistema unificado de trazabilidad y logging de eventos.

---

## Estructura de Paquetes
```text
com.vulnfollowup.backend
├── VulnFollowUpApplication.java         # Clase principal Spring Boot (excluye DataSourceAutoConfiguration)
├── conexion
│   └── DatabaseConnection.java          # Pool estático HikariCP y carga de variables de entorno (.env)
├── config
│   └── SecurityConfig.java              # Configuración Spring Security, BCrypt (coste 12) y autorización
├── controller
│   ├── AuthController.java              # POST /api/v1/auth/login (autenticación de usuarios)
│   ├── HealthController.java            # GET /api/v1/health (verificación API y base de datos)
│   ├── ActivoController.java            # GET /api/v1/activos (catálogo de activos)
│   ├── ProveedorController.java         # GET /api/v1/proveedores (proveedores TIC)
│   ├── VulnerabilidadController.java    # GET, POST /api/v1/vulnerabilidades (catálogo CVSS)
│   └── HallazgoController.java          # GET, POST /api/v1/hallazgos (vulnerabilidades en activos)
├── dto
│   ├── LoginRequestDto.java             # DTO de entrada para login (validado con Jakarta)
│   ├── UsuarioResponseDto.java          # DTO de respuesta con datos del usuario y sus roles
│   ├── ActivoDto.java                   # DTO para activos tecnológicos
│   ├── ProveedorDto.java                # DTO para proveedores TIC
│   ├── VulnerabilidadDto.java           # DTO para catálogo de vulnerabilidades
│   ├── HallazgoRequestDto.java          # DTO de entrada para registrar un hallazgo
│   └── HallazgoResponseDto.java         # DTO de salida enriquecido con nombres y CVEs
├── servicio
│   ├── UsuarioService.java              # Autenticación segura BCrypt y asignación de roles RBAC
│   ├── ActivoService.java               # Lógica de negocio y filtrado de activos
│   ├── ProveedorService.java            # Lógica de negocio de proveedores TIC
│   ├── VulnerabilidadService.java       # Validaciones CVSS, severidad y unicidad CVE
│   └── HallazgoService.java             # Validaciones de existencia, estados y unicidad N:M
├── dao
│   ├── UsuarioDao.java / UsuarioDaoJdbcImpl.java
│   ├── ActivoDao.java / ActivoDaoJdbcImpl.java
│   ├── ProveedorDao.java / ProveedorDaoJdbcImpl.java
│   ├── VulnerabilidadDao.java / VulnerabilidadDaoJdbcImpl.java
│   └── HallazgoDao.java / HallazgoDaoJdbcImpl.java
└── modelo
    ├── Usuario.java
    ├── Activo.java
    ├── Proveedor.java
    ├── Vulnerabilidad.java
    └── Hallazgo.java
```

---

## Requisitos Previos
1. Base de datos PostgreSQL levantada y sembrada:
   ```powershell
   # Desde la raíz del repositorio
   docker compose up -d
   .\database\seed.ps1
   ```
2. Archivo `.env` configurado en la raíz del repositorio con `DB_PORT=5433` (o el puerto configurado en Docker).

---

## Compilación y Ejecución

### 1. Compilar el proyecto
```powershell
cd backend
mvn clean compile
```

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

El servidor quedará a la escucha en `http://127.0.0.1:8080`.

---

## Endpoints REST v1 Disponibles

### 0. Autenticación y Control de Acceso
- **Ruta:** `POST /api/v1/auth/login`
- **Descripción:** Valida credenciales contra `usuarios`, verifica hash BCrypt (coste 12) y devuelve el usuario con sus roles asociados (`ADMINISTRADOR`, `ANALISTA_SEGURIDAD`, `AUDITOR`, `GESTOREQUIPO`).
- **Body JSON:** `LoginRequestDto` (`username` o `email`, `password`).
- **Códigos HTTP:** `200 OK` (autenticado), `401 UNAUTHORIZED` (credenciales inválidas), `400 BAD REQUEST` (validación Jakarta).

### 1. Estado del Servicio (`Health Check`)
- **Ruta:** `GET /api/v1/health`
- **Descripción:** Verifica que la API responde y valida una conexión activa contra la base de datos PostgreSQL usando `DatabaseConnection`.
- **Códigos HTTP:** `200 OK` (saludable), `503 SERVICE UNAVAILABLE` (falla BD).

### 2. Catálogo de Activos
- **Ruta:** `GET /api/v1/activos`
- **Descripción:** Devuelve la lista completa de activos protegidos en formato `ActivoDto`.
- **Filtros opcionales:** `GET /api/v1/activos?criticidad=CRITICA` (`BAJA`, `MEDIA`, `ALTA`, `CRITICA`).
- **Detalle por ID:** `GET /api/v1/activos/{id}` (`200 OK` o `404 NOT FOUND`).

### 3. Catálogo de Proveedores TIC
- **Ruta:** `GET /api/v1/proveedores`
- **Descripción:** Devuelve la lista completa de proveedores TIC (`ProveedorDto`) y su nivel de criticidad DORA/SGE.
- **Detalle por ID:** `GET /api/v1/proveedores/{id}` (`200 OK` o `404 NOT FOUND`).

### 4. Catálogo de Vulnerabilidades
- **Ruta:** `GET /api/v1/vulnerabilidades`
- **Descripción:** Lista todas las vulnerabilidades registradas con sus puntuaciones CVSS.
- **Detalle por ID:** `GET /api/v1/vulnerabilidades/{id}` (`200 OK` o `404 NOT FOUND`).
- **Creación:** `POST /api/v1/vulnerabilidades`
  - **Body JSON:** `VulnerabilidadDto` (`cveId`, `titulo`, `descripcion`, `vectorCvss`, `puntuacionCvss`, `severidad`, `publicadaEn`).
  - **Validaciones:** CVSS entre $0.0$ y $10.0$, severidad válida y no duplicidad de CVE.
  - **Códigos HTTP:** `201 CREATED`, `400 BAD REQUEST`, `409 CONFLICT`.

### 5. Gestión de Hallazgos
- **Ruta:** `GET /api/v1/hallazgos`
- **Descripción:** Devuelve la lista de hallazgos enriquecidos con el nombre del activo y el código CVE.
- **Detalle por ID:** `GET /api/v1/hallazgos/{id}` (`200 OK` o `404 NOT FOUND`).
- **Filtrado por Activo:** `GET /api/v1/hallazgos/activo/{activoId}` (`200 OK` o `404 NOT FOUND`).
- **Creación:** `POST /api/v1/hallazgos`
  - **Body JSON:** `HallazgoRequestDto` (`activoId`, `vulnerabilidadId`, `estado`, `prioridad`, `asignadoA`, `fechaLimite`).
  - **Validaciones:** Comprueba que tanto el activo como la vulnerabilidad existan en BBDD (`404 NOT FOUND` si alguno no existe), valida unicidad del par activo-vulnerabilidad (`409 CONFLICT`) y restringe los estados del ciclo de remediación.
  - **Códigos HTTP:** `201 CREATED`, `400 BAD REQUEST`, `404 NOT FOUND`, `409 CONFLICT`.

---

## Pruebas Rápidas con PowerShell
```powershell
# Comprobar salud del servicio
Invoke-RestMethod -Uri "http://127.0.0.1:8080/api/v1/health" | ConvertTo-Json -Depth 5

# Obtener activos y proveedores (DTOs)
Invoke-RestMethod -Uri "http://127.0.0.1:8080/api/v1/activos" | ConvertTo-Json -Depth 5
Invoke-RestMethod -Uri "http://127.0.0.1:8080/api/v1/proveedores" | ConvertTo-Json -Depth 5

# Obtener vulnerabilidades
Invoke-RestMethod -Uri "http://127.0.0.1:8080/api/v1/vulnerabilidades" | ConvertTo-Json -Depth 5

# Crear nueva vulnerabilidad
$nuevaVuln = @{
    cveId = "CVE-2026-9999"
    titulo = "Vulnerabilidad sintética de prueba REST"
    descripcion = "Fallo simulado para pruebas de integración de la Semana 2"
    vectorCvss = "CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:H/I:H/A:H"
    puntuacionCvss = 9.5
    severidad = "CRITICA"
    publicadaEn = "2026-11-14"
} | ConvertTo-Json

Invoke-RestMethod -Uri "http://127.0.0.1:8080/api/v1/vulnerabilidades" -Method Post -Body $nuevaVuln -ContentType "application/json" | ConvertTo-Json -Depth 5

# Crear nuevo hallazgo
$nuevoHallazgo = @{
    activoId = 1
    vulnerabilidadId = 2
    estado = "ABIERTO"
    prioridad = "ALTA"
} | ConvertTo-Json

Invoke-RestMethod -Uri "http://127.0.0.1:8080/api/v1/hallazgos" -Method Post -Body $nuevoHallazgo -ContentType "application/json" | ConvertTo-Json -Depth 5
```
