# Guía de Versión Demo y Conexión ASIR vía Tailscale (`09-12-2026`)

> **Hito asociado:** Entrega **«Conexión ASIR 09-12-2026»** (límite: **jueves 10 de diciembre de 2026 a las 08:30 CET**).  
> **Propósito:** Preparar una versión/paquete **demo limpio, reproducible y sin secretos reales** de **VulnFollowUp**, comprobar su compilación local en **PowerShell**, probar la conexión contra la máquina virtual (VM) de **ASIR** mediante **Tailscale** y subir la demo dejando evidencias gráficas de todo el proceso (incluidas incidencias y resolución).

---

## 1. Contenido exacto de la versión demo (sin secretos ni artefactos prohibidos)

La versión demo transferible a la VM de ASIR contiene únicamente los artefactos mínimos necesarios para levantar PostgreSQL `16.8-bookworm`, la API REST Java 25 (`HTTPS 8443`) y los archivos estáticos compilados del cliente web/escritorio:

| Elemento | Origen en el repositorio | Incluido en demo | Motivo |
| :--- | :--- | :---: | :--- |
| JAR ejecutable Spring Boot | `backend/target/backend-1.0.0-SNAPSHOT.jar` | Sí (fuera de Git) | Arranca la API REST Java 25 (`Capas Cerradas`, `JDBC + HikariCP`) sin compilar Maven en la VM. |
| Descriptor y esquema XML | `infra-config/infraestructura.xml` y `.xsd` | Sí | Validación *fail-fast* anti-XXE al arranque (`XMLConfigurationLoader`). |
| Orquestación PostgreSQL | `compose.yaml` | Sí | Contenedor `postgres:16.8-bookworm` en `127.0.0.1:5433` con Docker Secret. |
| Esquema y datos sintéticos | `database/` (`V001`–`V004`, `seeds/`, `seed.sql`, `seed.sh`, `seed.ps1`) | Sí | Crea las `12` tablas e inyecta usuarios sintéticos (`ADMIN`, `ANALYST`, `VIEWER`) y casos DORA. |
| Plantillas y scripts TLS | `secrets/*.example`, `secrets/SECRETS.md`, `scripts/generar-certificado-dev.*` | Sí | Permiten a ASIR generar credenciales y `keystore/localhost.p12` directamente en destino. |
| Lotes de prueba JSON | `data/valid/` (`assets.json`, `providers.json`, `vulnerabilities_valid.json`) | Sí | Pruebas funcionales en la demo (importación transaccional). |
| Cliente DI compilado | `desktop-client/dist/` (compilado con `npm run build`) | Opcional / Sí (fuera de Git) | Bundle estático Angular 22 + Ionic 9 listo para servir tras proxy inverso o servidor web. |
| Secretos y dependencias locales | `secrets/*.txt`, `keystore/*.p12`, `.env`, `node_modules/`, `target/` completo | **NO (Prohibido)** | Nunca se suben a Git ni se comparten por chat; las claves reales se crean localmente en la VM. |

---

## 2. Verificación previa y empaquetado limpio en Windows (PowerShell)

Antes de subir nada a la VM de ASIR, verifica en local que tanto el backend Java 25 como el cliente Angular/Ionic compilan limpiamente:

```powershell
# 1. Desde la raíz del repositorio: compilar y empaquetar JAR ejecutable del backend
mvn -f backend\pom.xml package -DskipTests
Get-ChildItem backend\target\backend-1.0.0-SNAPSHOT.jar

# 2. Ejecutar la batería de pruebas JUnit 5 (con Docker Desktop activo ejecuta 19/19)
mvn -f backend\pom.xml test

# 3. Verificar tipos y generar bundle estático del cliente web/escritorio
Push-Location desktop-client
npm run typecheck
npm run build
Pop-Location
```

### Generar un `.zip` demo limpio (fuera del repositorio) para subir a la VM

Este bloque ensambla un paquete temporal limpio en `$env:TEMP` sin tocar el repositorio Git ni copiar ningún `secrets/*.txt` o `keystore/*.p12`:

```powershell
$repoRoot = Get-Location
$stageDir = Join-Path $env:TEMP "vulnfollowup-demo-asir"
$zipPath  = Join-Path $env:TEMP "vulnfollowup-demo-asir.zip"

if (Test-Path $stageDir) { Remove-Item -Recurse -Force $stageDir }
if (Test-Path $zipPath)  { Remove-Item -Force $zipPath }

New-Item -ItemType Directory -Path $stageDir | Out-Null
Copy-Item -Path (Join-Path $repoRoot "compose.yaml") -Destination $stageDir
Copy-Item -Path (Join-Path $repoRoot "README.md") -Destination $stageDir
Copy-Item -Path (Join-Path $repoRoot "backend\target\backend-1.0.0-SNAPSHOT.jar") -Destination $stageDir
Copy-Item -Recurse -Path (Join-Path $repoRoot "infra-config") -Destination (Join-Path $stageDir "infra-config")
Copy-Item -Recurse -Path (Join-Path $repoRoot "database") -Destination (Join-Path $stageDir "database")
Copy-Item -Recurse -Path (Join-Path $repoRoot "scripts") -Destination (Join-Path $stageDir "scripts")
Copy-Item -Recurse -Path (Join-Path $repoRoot "data\valid") -Destination (Join-Path $stageDir "data\valid")

New-Item -ItemType Directory -Path (Join-Path $stageDir "secrets") | Out-Null
Copy-Item -Path (Join-Path $repoRoot "secrets\SECRETS.md") -Destination (Join-Path $stageDir "secrets")
Copy-Item -Path (Join-Path $repoRoot "secrets\*.example") -Destination (Join-Path $stageDir "secrets")

if (Test-Path (Join-Path $repoRoot "desktop-client\dist")) {
    Copy-Item -Recurse -Path (Join-Path $repoRoot "desktop-client\dist") -Destination (Join-Path $stageDir "desktop-client-dist")
}

# Comprobar que no se coló ningún secreto ni certificado local
Get-ChildItem -Path $stageDir -Recurse -File -Include *.txt,*.p12,*.key,*.pem,.env |
    Where-Object {
        ($_.Extension -eq ".txt" -and $_.Name -notlike "*.example") -or
        ($_.Extension -in ".p12", ".key", ".pem") -or
        ($_.Name -eq ".env")
    }

Compress-Archive -Path "$stageDir\*" -DestinationPath $zipPath -CompressionLevel Optimal
Get-Item $zipPath | Format-Table Name, Length
```

---

## 3. Prueba de acceso por Tailscale y subida a la VM de ASIR (PowerShell)

> **Coordinación confirmada DAM / ASIR (`09-12-2026`):** 1) primer acuerdo de forma **presencial**; 2) propuesta posterior por **correo electrónico** con **Tailscale** y el enlace de invitación a **Slack**; 3) operativa técnica, desbloqueos (Fail2ban) y subida de la demo preliminar en **Slack (`#grupo-3`, workspace `Vulnserver`)** hacia el host `vulnserver` (`100.75.19.101`, carpeta `/opt/vulnserver/dam/`, usuario `mgarcia` en grupo `damteam`).

Asegúrate previamente con el compañero de ASIR de que **la máquina virtual esté encendida** y conectada a su *tailnet* compartida.

```powershell
# 1. Comprobar que tu equipo está conectado a Tailscale y ver nodos/IPs disponibles
tailscale status

# 2. Probar latencia y túnel Tailscale contra el nodo de ASIR (sustituye <nodo-o-ip-tailscale>)
tailscale ping <nodo-o-ip-tailscale>
Test-NetConnection -ComputerName <ip-tailscale> -Port 22

# 3. Probar acceso interactivo por SSH (guarda captura del login exitoso o primera incidencia)
ssh <usuario_asir>@<ip-tailscale> "mkdir -p ~/vulnfollowup-demo"

# 4. Subir el paquete demo ZIP por SCP cifrado sobre Tailscale
scp "$env:TEMP\vulnfollowup-demo-asir.zip" "<usuario_asir>@<ip-tailscale>:~/vulnfollowup-demo/"
```

> **Alternativa si la VM tiene acceso directo a GitHub:** en lugar de copiar el `.zip`, ASIR puede clonar la rama autorizada (`git clone -b desarrollo <url-del-repo>`) y compilar o recibir únicamente el `.jar` por `scp`.

---

## 4. Arranque rápido (*smoke test*) dentro de la VM Linux de ASIR

Una vez dentro de la VM por `ssh <usuario_asir>@<ip-tailscale>`, descomprime el paquete y genera los secretos locales directamente en destino (sin escribir contraseñas reales en Git):

```bash
cd ~/vulnfollowup-demo
unzip -o vulnfollowup-demo-asir.zip

# 1. Crear credenciales locales (UTF-8 sin salto de línea final) y proteger permisos
mkdir -p secrets keystore
printf '%s' 'CAMBIAR_CLAVE_BD_LOCAL' > secrets/db_password.txt
printf '%s' 'CAMBIAR_CLAVE_KEYSTORE' > secrets/ssl_keystore_password.txt
chmod 600 secrets/*.txt

# 2. Generar certificado PKCS#12 local y normalizar permisos de scripts
chmod +x scripts/generar-certificado-dev.sh database/seed.sh
./scripts/generar-certificado-dev.sh

# 3. Levantar PostgreSQL 16.8 en Docker y aplicar migraciones + semillas sintéticas
docker compose up -d
docker compose ps
./database/seed.sh

# 4. Arrancar la API REST Java 25 sobre HTTPS 8443
#    (ampliando CORS si el cliente accede por la IP Tailscale o dominio interno)
java -jar backend-1.0.0-SNAPSHOT.jar
```

Si la API se consulta desde otro navegador de la *tailnet*, puedes añadir el origen permitido al lanzar Java sin recompilar:

```bash
java -Dapp.cors.allowed-origins="http://localhost:[*],https://localhost:[*],https://<ip-tailscale>:[*]" -jar backend-1.0.0-SNAPSHOT.jar
```

Comprobación de salud desde la propia VM y desde Windows vía Tailscale:

```powershell
# En Windows (PowerShell): probar acceso remoto HTTPS 8443 por Tailscale
curl.exe -k -i "https://<ip-tailscale>:8443/api/v1/health"
```

---

## 5. Incidencias frecuentes y checklist de capturas para la entrega

| Síntoma / Incidencia | Causa probable | Solución rápida |
| :--- | :--- | :--- |
| `tailscale ping` o `ssh` da *timeout* | La VM está apagada o con el servicio `tailscaled` detenido. | Avisar al compañero de ASIR para encender la VM y comprobar `tailscale status` en ambos extremos. |
| `ssh` / `curl` a puerto `22` o `8443` rechazado | Firewall local en la VM (`ufw` / `firewalld`) bloqueando la interfaz `tailscale0`. | Permitir tráfico en la interfaz `tailscale0` o abrir temporalmente `8443/tcp` para la prueba. |
| Error `IllegalStateException` XML/XSD o contraseña al arrancar el JAR | Se arrancó el `.jar` fuera de `~/vulnfollowup-demo` o `secrets/*.txt` tiene BOM/saltos de línea extra. | Arrancar desde la carpeta raíz que contiene `infra-config/` y recrear `secrets/*.txt` con `printf '%s' ...` (mínimo 6 caracteres para `keytool`). |
| `curl.exe` falla por certificado no confiable | El keystore autogenerado (`localhost.p12`) está autofirmado para desarrollo. | Usar `curl.exe -k` en pruebas o aceptar la excepción en el navegador (`https://<ip-tailscale>:8443/api/v1/health`). |
| Error CORS desde el navegador | El origen remoto (`https://<ip-tailscale>:...`) no coincide con `localhost`/`127.0.0.1`. | Pasar `-Dapp.cors.allowed-origins=...` al ejecutar el `.jar`. |

### Capturas recomendadas para documentar la entrega

1. Evidencia del canal de comunicación habilitado con el compañero de ASIR y confirmación de VM encendida.
2. Terminal PowerShell mostrando `tailscale status`, `tailscale ping` y conexión `Test-NetConnection` / `ssh`.
3. Terminal PowerShell mostrando la subida satisfactoria del archivo/paquete demo mediante `scp` (o clonado limpio).
4. Registro visual de cualquier incidencia encontrada (por ejemplo, timeout con VM apagada, permisos o firewall) y su resolución posterior.
5. Respuesta `200 OK` (`{"status":"UP"}`) en `/api/v1/health` verificando conectividad completa hasta PostgreSQL `16.8`.
