# Backend (`backend/`)

## Propósito
Servidor de **API REST en Java** para **VulnFollowUp**, encargado de centralizar la lógica de negocio, validaciones y la persistencia de datos sobre **PostgreSQL**.

---

## Arquitectura y Tecnologías
- **Java 17 LTS**: Estándar para máxima compatibilidad y reproducibilidad.
- **Spring Boot 3.3.5 (Web)**: Framework ligero para exponer los endpoints REST v1, controladores y serialización JSON (Jackson).
- **Persistencia con JDBC Puro y Patrón DAO**: Separación estricta de responsabilidades sin ORM (sin Hibernate/JPA), utilizando `Connection`, `PreparedStatement` y `ResultSet` con `try-with-resources`.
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
├── controller
│   ├── HealthController.java            # GET /api/v1/health (verificación API y base de datos)
│   ├── ActivoController.java            # GET /api/v1/activos (catálogo de activos)
│   └── ProveedorController.java         # GET /api/v1/proveedores (proveedores TIC)
├── dao
│   ├── UsuarioDao.java                  # Interfaz DAO para autenticación y usuarios
│   ├── UsuarioDaoJdbcImpl.java          # Implementación JDBC puro para usuarios
│   ├── ActivoDao.java                   # Interfaz DAO para activos
│   ├── ActivoDaoJdbcImpl.java           # Implementación JDBC puro para activos
│   ├── ProveedorDao.java                # Interfaz DAO para proveedores
│   └── ProveedorDaoJdbcImpl.java        # Implementación JDBC puro para proveedores
└── modelo
    ├── Usuario.java                     # POJO de la tabla 'usuarios'
    ├── Activo.java                      # POJO de la tabla 'activos'
    └── Proveedor.java                   # POJO de la tabla 'proveedores'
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
mvn compile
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

### 1. Estado del Servicio (`Health Check`)
- **Ruta:** `GET /api/v1/health`
- **Descripción:** Verifica que la API responde y valida una conexión activa contra la base de datos PostgreSQL usando `DatabaseConnection`.
- **Códigos HTTP:** `200 OK` (saludable), `503 SERVICE UNAVAILABLE` (falla BD).
- **Ejemplo de Respuesta:**
  ```json
  {
    "service": "VulnFollowUp Backend API",
    "timestamp": "2026-11-09T11:29:03.365020400Z",
    "status": "UP",
    "database": "CONNECTED",
    "databaseCatalog": "vulnfollowup_dev"
  }
  ```

### 2. Catálogo de Activos
- **Ruta:** `GET /api/v1/activos`
- **Descripción:** Devuelve la lista completa de activos protegidos registrados en PostgreSQL.
- **Filtros opcionales:** `GET /api/v1/activos?criticidad=CRITICA` (`BAJA`, `MEDIA`, `ALTA`, `CRITICA`).
- **Detalle por ID:** `GET /api/v1/activos/{id}` (`200 OK` o `404 NOT FOUND`).

### 3. Catálogo de Proveedores TIC
- **Ruta:** `GET /api/v1/proveedores`
- **Descripción:** Devuelve la lista completa de proveedores TIC y su nivel de criticidad DORA/SGE.
- **Detalle por ID:** `GET /api/v1/proveedores/{id}` (`200 OK` o `404 NOT FOUND`).

---

## Pruebas Rápidas con PowerShell
```powershell
# Comprobar salud del servicio
Invoke-RestMethod -Uri "http://127.0.0.1:8080/api/v1/health" | ConvertTo-Json -Depth 5

# Obtener activos
Invoke-RestMethod -Uri "http://127.0.0.1:8080/api/v1/activos" | ConvertTo-Json -Depth 5

# Obtener proveedores
Invoke-RestMethod -Uri "http://127.0.0.1:8080/api/v1/proveedores" | ConvertTo-Json -Depth 5
```
