# Política de Seguridad (`SECURITY.md`)

Este documento establece las normas de seguridad para la gestión de credenciales y secretos, el cifrado en tránsito, los controles defensivos implementados, los datos de prueba sintéticos y la comunicación privada de incidentes en **VulnFollowUp**.

---

## 1. Gestión de Credenciales, Secretos y Configuración Segura

### 1.1. Reglas Estrictas
- **Prohibido versionar secretos:** Ningún archivo rastreado por Git puede contener contraseñas reales, tokens de acceso personal (PAT), claves de API, ficheros locales `secrets/*.txt`, almacenes TLS o de firma (`keystore/*.p12`, `*.pem`, `*.key`, `*.p12`, `*.pfx`, `*.jks`, `*.keystore`), entornos locales con claves (`*.local.postman_environment.json`) ni archivos `.env` / `.env.*` residuales.
- **Separación entre configuración XML/XSD y secretos locales (sin `.env` ni `dotenv`):**
  - El proyecto **no** utiliza archivos `.env` ni librerías `dotenv`.
  - Los parámetros de infraestructura no sensibles se versionan en [`infra-config/infraestructura.xml`](./infra-config/infraestructura.xml) y se validan *fail-fast* contra [`infra-config/infraestructura.xsd`](./infra-config/infraestructura.xsd) en la fase *bootstrap* (`XMLEnvironmentPostProcessor` y `XMLConfigurationLoader` en `com.vulnfollowup.backend.config.bootstrap`).
  - En [`secrets/`](./secrets/SECRETS.md) solo se versionan `secrets/SECRETS.md` y las plantillas sin credenciales reales (`secrets/db_password.txt.example` y `secrets/ssl_keystore_password.txt.example`).
  - Las credenciales locales (`secrets/db_password.txt`, `secrets/ssl_keystore_password.txt`) y el certificado TLS PKCS#12 local (`keystore/localhost.p12`, generado mediante [`scripts/generar-certificado-dev.ps1`](./scripts/generar-certificado-dev.ps1) o [`.sh`](./scripts/generar-certificado-dev.sh)) son estrictamente locales y están excluidos en [`.gitignore`](./.gitignore).
- **Docker Secrets y sin contraseñas embebidas:** [`compose.yaml`](./compose.yaml) fija explícitamente la versión de imagen (`postgres:16.8-bookworm`, sin `:latest`) y monta `./secrets/db_password.txt` como **Docker Secret** de solo lectura (`POSTGRES_PASSWORD_FILE: /run/secrets/db_password`), impidiendo arrancar con valores por defecto inseguros o contraseñas en texto claro en el repositorio.
- **Superficie de red mínima y cifrado en tránsito:** El contenedor PostgreSQL publica su puerto únicamente en `127.0.0.1:${POSTGRES_PORT:-5433}:5432` (interfaz *loopback* local) sin paneles web de administración expuestos, y la API REST Spring Boot atiende únicamente por **HTTPS/TLS obligatorio en el puerto `8443`** (`PKCS#12`, alias `vulnfollowup`).
- **Control automático en CI y empaquetado seguro:** El workflow [`.github/workflows/repo-hygiene.yml`](./.github/workflows/repo-hygiene.yml) bloquea en cada *push* y *PR* hacia `desarrollo` y `main` cualquier secreto rastreado, el uso de `:latest` o puertos fuera de `127.0.0.1`. Asimismo, los scripts de empaquetado de entregas (`scripts/empaquetar-hito-seguimiento.ps1`) excluyen automáticamente secretos, keystores y archivos locales sensibles.

### 1.2. Comprobación Previa a Cada Commit
Antes de ejecutar `git commit`, cada integrante debe revisar qué entra en el índice de Git:

```powershell
git status -sb
git diff --cached
```

Verifica que no aparezcan archivos como `secrets/*.txt`, `keystore/*.p12`, `*.local.postman_environment.json`, `uploads/`, `logs/`, `.env`, `.env.*`, `local.properties`, `application-local.*`, `*.jks`, `*.pem`, `*.key` ni volcados `.dump`.

---

## 2. Actuación ante Exposición Accidental de una Credencial

Si un secreto, contraseña, certificado o token llega a incluirse en un commit local o remoto:

1. **No reproducir el secreto:** No pegues la credencial expuesta en Issues, comentarios de Pull Request, chats ni informes.
2. **Revocar y rotar inmediatamente:**
   - **Token o clave de GitHub / servicio externo:** revócalo de inmediato en el panel del proveedor y genera uno nuevo.
   - **Contraseña de base de datos local:** sustitúyela en `secrets/db_password.txt` y actualiza la clave del rol en PostgreSQL (o recrea el contenedor/volumen local `vulnfollowup_pgdata` con `docker compose down -v` únicamente en entorno local de desarrollo).
   - **Contraseña del keystore TLS local:** cámbiala en `secrets/ssl_keystore_password.txt` (mínimo 6 caracteres) y regenera `keystore/localhost.p12` ejecutando `.\scripts\generar-certificado-dev.ps1` (o `./scripts/generar-certificado-dev.sh`).
3. **Retirar del repositorio:**
   - Si el commit **aún no se ha subido (`git push`)**: corrige el archivo, sácalo del área de preparación con `git rm --cached <archivo>` y enmienda el commit local antes de compartirlo.
   - Si el commit **ya se subió al remoto**: un nuevo commit que borre el archivo **no elimina el secreto del historial**. Informa de inmediato al equipo (**Ivanna, Mateo y Sergio**) para dar la credencial por comprometida permanentemente, rotarla y coordinar la limpieza segura sin destruir trabajo en curso.

---

## 3. Controles de Seguridad Implementados en la Arquitectura (OWASP)

Todo cambio en el código debe respetar las salvaguardas activas en la plataforma:

- **Arranque XML seguro (anti-XXE) y enmascarado:** [`XMLConfigurationLoader`](./backend/src/main/java/com/vulnfollowup/backend/config/bootstrap/XMLConfigurationLoader.java) valida `infraestructura.xml` frente a `infraestructura.xsd` aplicando `FEATURE_SECURE_PROCESSING`, `disallow-doctype-decl` y bloqueo de DTD/esquemas externos; [`DbProperties`](./backend/src/main/java/com/vulnfollowup/backend/config/DbProperties.java) enmascara la contraseña (`password=****`) en `toString()` para evitar fugas en logs.
- **Autenticación, RBAC *stateless* y CORS acotado:** [`SecurityConfig`](./backend/src/main/java/com/vulnfollowup/backend/config/SecurityConfig.java) aplica sesiones `STATELESS`, autenticación HTTP Basic sobre HTTPS `8443`, `BCryptPasswordEncoder(12)`, cierre por defecto (`anyRequest().denyAll()`) para los perfiles `ADMIN`, `ANALYST` y `VIEWER`, y orígenes CORS configurables (`app.cors.allowed-origins`) sin comodín abierto `*`.
- **Anti-suplantación y segregación de funciones:** `SecurityContextHelper` resuelve siempre la identidad real del usuario autenticado en servidor para comentarios, evidencias, importaciones, informes y doble verificación (bloqueando la autoverificación en remediaciones).
- **Integridad de consultas, entradas y ficheros:** `PreparedStatement` en los 10 DAOs (anti-SQLi), validación IP literal sin resolución DNS mediante `InetAddress.ofLiteral`, límite multipart de `10MB` en [`application.properties`](./backend/src/main/resources/application.properties) (anti-DoS), saneamiento anti-*Path Traversal* + huella `SHA-256` en [`EvidenciaService`](./backend/src/main/java/com/vulnfollowup/backend/servicio/EvidenciaService.java) y protección anti-*CSV Injection* (`CWE-1236`) en [`InformeService`](./backend/src/main/java/com/vulnfollowup/backend/servicio/InformeService.java).
- **Aislamiento de clientes (`ADR-001`):** Ni `desktop-client/` (que almacena la sesión efímera por pestaña en `sessionStorage`) ni `android-app/` se conectan nunca directamente a PostgreSQL; toda comunicación pasa por la API REST Java sobre HTTPS.

---

## 4. Datos de Prueba Sintéticos

- Todos los conjuntos de datos en `database/seeds/` (con usuarios `ADMIN`, `ANALYST` y `VIEWER` protegidos mediante hashes **BCrypt** de coste 12 en `S001`), `data/valid/`, `data/invalid/` y `backend/tests/` (`sample-evidence.txt` y la plantilla `VulnFollowUp-Local.postman_environment.example.json` sin contraseñas guardadas) deben ser **100 % sintéticos**.
- No utilices nombres personales reales, correos corporativos reales, direcciones IP privadas reales de terceros ni evidencias o informes confidenciales.

---

## 5. Comunicación Privada de Incidencias de Seguridad

Si detectas una vulnerabilidad de seguridad en el código de **VulnFollowUp**, una dependencia vulnerable crítica o una fuga de credenciales:

1. **No abras un Issue público ni adjuntes detalles de explotación en una Pull Request abierta.**
2. **Canales privados de notificación:**
   - Utiliza la función **Private Vulnerability Reporting** de GitHub Security Advisories en el repositorio privado (`Security` → `Report a vulnerability`), o bien
   - Comunícalo directamente por el canal privado entre los **tres integrantes del proyecto** (**Ivanna** `@ivannasimosa0308`, **Mateo** `@mateogit6222` y **Sergio**) y el docente responsable del módulo.
3. **Información a incluir en el aviso privado:**
   - Componente afectado (`backend`, `desktop-client`, `android-app`, `database`, `infra-config`, `secrets`/`keystore`, `scripts` o configuración Docker/CI).
   - Descripción técnica del problema y pasos para reproducirlo sin incluir secretos en texto claro.
   - Propuesta de mitigación o parche.
