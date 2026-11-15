## 1. Entorno y Precondiciones

1. **Base de Datos**: PostgreSQL 16 en contenedor Docker (`vulnfollowup-postgres`) en estado *healthy*.
   ```bash
   docker compose up -d
   ```
2. **Datos Semilla**: Base de datos inicializada con las migraciones `V001`-`V004` y semillas `S001`-`S004` cargadas.
3. **Usuarios de Prueba Disponibles**:
  - Administrador: `admin_sec@banco-vuln.es` (Rol `ADMIN`)
  - Analista: `analyst_sec@banco-vuln.es` (Rol `ANALYST`)
  - Auditor/Cliente: `viewer_audit@banco-vuln.es` (Rol `VIEWER`)
4. **Backend en Ejecución**: API REST activa en `http://localhost:8080`.

---

## 2. Matriz de Casos de Prueba

---

### CP-AUTH-01: Autenticación Exitosa (Login Correcto)
- **Objetivo**: Verificar que un usuario con credenciales correctas inicia sesión satisfactoriamente y recibe el DTO de respuesta seguro.
- **Método y URL**: `POST /api/v1/auth/login`
- **Headers**: `Content-Type: application/json`
- **Cuerpo de Petición (Request Body)**:
  ```json
  {
    "email": "analyst_sec@banco-vuln.es",
    "password": "Password123!"
  }
  ```
- **Resultado Esperado**:
  - Código HTTP: `200 OK`
  - Cuerpo de Respuesta:
    ```json
    {
      "id": 2,
      "nombreUsuario": "analyst_sec",
      "email": "analyst_sec@banco-vuln.es",
      "activo": true,
      "rol": "ANALYST"
    }
    ```
- **Criterio de Aceptación**: Se recibe `200 OK`, el campo `rol` es `ANALYST` y se garantiza que el campo `passwordHash` **nunca** aparece en el JSON de respuesta.

---

### CP-AUTH-02: Autenticación Fallida por Contraseña Errónea
- **Objetivo**: Comprobar que el sistema rechaza el intento de acceso con contraseña inválida y no expone detalles internos.
- **Método y URL**: `POST /api/v1/auth/login`
- **Headers**: `Content-Type: application/json`
- **Cuerpo de Petición (Request Body)**:
  ```json
  {
    "email": "analyst_sec@banco-vuln.es",
    "password": "PasswordTotalmenteErronea999"
  }
  ```
- **Resultado Esperado**:
  - Código HTTP: `401 Unauthorized`
  - Cuerpo de Respuesta: Mensaje descriptivo de credenciales inválidas.
- **Criterio de Aceptación**: El acceso es denegado con código `401` y se genera una traza en el log de auditoría del servidor.

---

### CP-AUTH-03: Autenticación Fallida por Usuario Inexistente
- **Objetivo**: Comprobar el comportamiento cuando el email no existe en la base de datos.
- **Método y URL**: `POST /api/v1/auth/login`
- **Headers**: `Content-Type: application/json`
- **Cuerpo de Petición (Request Body)**:
  ```json
  {
    "email": "no_existo@banco-vuln.es",
    "password": "CualquierPassword123"
  }
  ```
- **Resultado Esperado**:
  - Código HTTP: `401 Unauthorized`
- **Criterio de Aceptación**: Devuelve `401 Unauthorized` con el mismo mensaje genérico para evitar la enumeración de usuarios.

---

### CP-ACT-01: Consulta del Catálogo Completo de Activos
- **Objetivo**: Verificar que el endpoint de inventario devuelve todos los activos registrados a través de la capa de servicio y DTO.
- **Método y URL**: `GET /api/v1/activos`
- **Headers**: `Accept: application/json`
- **Resultado Esperado**:
  - Código HTTP: `200 OK`
  - Cuerpo de Respuesta: Arreglo JSON con los 10 activos cargados (cada uno con `nombre`, `codigoInventario`, `tipoActivo`, `direccionIp`, `criticidad`, etc.).
- **Criterio de Aceptación**: Lista con tamaño igual a los 10 registros de la BBDD, sin acceso directo del controlador al DAO.

---

### CP-ACT-02: Filtrado de Activos por Criticidad
- **Objetivo**: Verificar que el parámetro de consulta `criticidad` filtra adecuadamente en base de datos.
- **Método y URL**: `GET /api/v1/activos?criticidad=CRITICA`
- **Headers**: `Accept: application/json`
- **Resultado Esperado**:
  - Código HTTP: `200 OK`
  - Cuerpo de Respuesta: Lista que contiene **únicamente** los activos clasificados con criticidad `CRITICA` (ej. *API de pagos*, *Core Banking*, *Base de datos de clientes*, *Portal Web Banca Online*).
- **Criterio de Aceptación**: Todos los elementos devueltos cumplen estrictamente `"criticidad": "CRITICA"`.

---

### CP-HAL-01: Consulta de Hallazgos Operativos
- **Objetivo**: Verificar que se obtienen los hallazgos que vinculan activos y vulnerabilidades detectadas.
- **Método y URL**: `GET /api/v1/hallazgos`
- **Headers**: `Accept: application/json`
- **Resultado Esperado**:
  - Código HTTP: `200 OK`
  - Cuerpo de Respuesta: Lista de hallazgos con campos `id`, `activoId`, `vulnerabilidadId`, `estado` (`ABIERTO`, `EN_REVISION`, etc.) y `prioridad`.
- **Criterio de Aceptación**: Se devuelven los registros existentes con código `200 OK`.

---

### CP-RBAC-01: Control de Acceso Denegado a Perfil No Autorizado
- **Objetivo**: Comprobar que un usuario con rol `VIEWER` no puede dar de alta recursos protegidos (operaciones de escritura).
- **Método y URL**: `POST /api/v1/proveedores` (o `/api/v1/activos`)
- **Headers**: Autenticado como `VIEWER` (`viewer_audit@banco-vuln.es`)
- **Cuerpo de Petición**: Objeto de alta de proveedor o activo.
- **Resultado Esperado**:
  - Código HTTP: `403 Forbidden`
- **Criterio de Aceptación**: El backend intercepta la petición y bloquea la operación con código `403` sin modificar la base de datos.

---

## 3. Guía Rápida de Ejecución (Para que se pueda probar desde una terminal)

Para ejecutar y validar estos casos de prueba en tu máquina local (como los tres utilizamos Windows lo podemos hacer en Powershell):

```powershell
# 1. Probar Login Correcto (CP-AUTH-01)
$bodyLoginOk = @{
    email = "analyst_sec@banco-vuln.es"
    password = "Password123!"
} | ConvertTo-Json

Invoke-RestMethod -Uri "http://localhost:8080/api/v1/auth/login" -Method Post -Body $bodyLoginOk -ContentType "application/json"

# 2. Probar Login Erróneo (CP-AUTH-02)
$bodyLoginFail = @{
    email = "analyst_sec@banco-vuln.es"
    password = "PasswordErronea!"
} | ConvertTo-Json

try {
    Invoke-RestMethod -Uri "http://localhost:8080/api/v1/auth/login" -Method Post -Body $bodyLoginFail -ContentType "application/json"
} catch {
    Write-Host "Rechazo de credenciales verificado: Código HTTP $($_.Exception.Response.StatusCode)" -ForegroundColor Green
}

# 3. Consultar todos los activos (CP-ACT-01)
Invoke-RestMethod -Uri "http://localhost:8080/api/v1/activos" -Method Get

# 4. Filtrar activos críticos (CP-ACT-02)
Invoke-RestMethod -Uri "http://localhost:8080/api/v1/activos?criticidad=CRITICA" -Method Get
```
