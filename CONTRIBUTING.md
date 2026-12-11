# Guía de Contribución (`CONTRIBUTING.md`)

Bienvenido/a al repositorio de **VulnFollowUp**. Este documento define las normas de colaboración del equipo, la arquitectura de configuración local segura (sin `.env`), el flujo de ramas en Git, los comandos en **PowerShell**, los criterios de revisión cruzada y las verificaciones previas a cada Pull Request.

---

## 1. Principios de Trabajo en Equipo y Revisiones Cruzadas

1. **Equipo de tres integrantes y responsabilidad compartida:** El desarrollo se organiza entre **Ivanna, Mateo y Sergio**, coordinando el reparto de tareas técnicas y transversales recogido en [`docs/planning/weekly-workflow.md`](./docs/planning/weekly-workflow.md).
2. **Identidad individual en Git:** Cada integrante debe configurar su propio `user.name` y `user.email` locales antes de realizar commits. Nunca se debe trabajar ni confirmar cambios con la identidad de otro compañero.
3. **Revisión cruzada obligatoria por Pull Request:** Ningún cambio entra en `desarrollo` ni en `main` mediante push directo. Toda integración se realiza mediante **Pull Request (PR)** revisada y aprobada según las reglas del equipo:
   - **Backend y código núcleo (Ivanna ↔ Mateo):** las PRs de **Mateo** (`trabajo/mateo`) las revisa **Ivanna**, y las PRs de **Ivanna** (`trabajo/ivanna`) las revisa **Mateo**.
   - **Rama de Sergio (`trabajo/sergio`):** las PRs de **Sergio** son revisadas y aprobadas indistintamente por **Ivanna o por Mateo** antes de integrarse en `desarrollo`.
4. **Prohibición de comandos destructivos:** Queda prohibido ejecutar `git reset --hard`, `git clean -fd`, `git push --force` (`-f`), eliminar las ramas permanentes o reescribir el historial compartido.
5. **Tolerancia cero con secretos en Git (OWASP):** Antes de ejecutar `git add` o `git commit`, es obligatorio inspeccionar `git status -sb` y `git diff --cached` para evitar subir contraseñas, certificados, copias locales o artefactos compilados. Consulta la política completa en [`SECURITY.md`](./SECURITY.md).

---

## 2. Estructura de Ramas Permanentes

El repositorio mantiene **exactamente cinco ramas permanentes** en `origin`:

| Rama | Propósito | Integración permitida |
| :--- | :--- | :--- |
| `main` | Versiones e hitos estables listos para demostración o entrega (ej. `v0.6.0-hito-seguimiento`). | Solo mediante PR desde `desarrollo` (*merge commit*). |
| `desarrollo` | Rama de integración continua del equipo y pruebas conjuntas. | Mediante PR desde las ramas personales `trabajo/*` (*merge commit*). |
| `trabajo/ivanna` | Rama de trabajo personal de Ivanna. | Push directo de Ivanna y merges desde `desarrollo`. |
| `trabajo/mateo` | Rama de trabajo personal de Mateo. | Push directo de Mateo y merges desde `desarrollo`. |
| `trabajo/sergio` | Rama de trabajo personal de Sergio. | Push directo de Sergio y merges desde `desarrollo`. |

### Reglas de Integración
- **Merge commits (`--no-ff`):** Las integraciones hacia `desarrollo` y `main` utilizan **merge commits** para conservar la trazabilidad exacta de las ramas permanentes.
- **No eliminar ramas permanentes:** Al cerrar una Pull Request en GitHub, **nunca** pulses el botón *Delete branch*, ya que `trabajo/ivanna`, `trabajo/mateo`, `trabajo/sergio` y `desarrollo` son permanentes.
- **No usar Squash ni Rebase:** Al reutilizarse las ramas personales tras cada entrega, usar *Squash and merge* o *Rebase and merge* provoca divergencias de historial y conflictos repetidos.

---

## 3. Configuración Segura del Entorno (sin `.env`) y Estructura del Proyecto

El proyecto ya **no utiliza archivos `.env` ni librerías `dotenv`**. La configuración y el aislamiento de credenciales siguen este esquema:

| Elemento | Ruta en el repositorio | Función y estado en Git |
| :--- | :--- | :--- |
| **Descriptor XML y esquema XSD** | [`infra-config/infraestructura.xml`](./infra-config/infraestructura.xml) y [`infraestructura.xsd`](./infra-config/infraestructura.xsd) | **Versionados**. Validación *fail-fast* anti-XXE en arranque temprano (*bootstrap*) mediante `XMLEnvironmentPostProcessor` y `XMLConfigurationLoader` (`com.vulnfollowup.backend.config.bootstrap`). |
| **Secretos locales** | `secrets/db_password.txt` y `secrets/ssl_keystore_password.txt` | **Ignorados por Git** (`secrets/*.txt`). Se crean localmente copiando las plantillas `*.example` según [`secrets/SECRETS.md`](./secrets/SECRETS.md). Consumidos por Docker Secrets y el backend Java. |
| **Keystore TLS local** | `keystore/localhost.p12` | **Ignorado por Git** (`keystore/*.p12`). Certificado PKCS#12 local (alias `vulnfollowup`, puerto HTTPS **`8443`**) generado con [`scripts/generar-certificado-dev.ps1`](./scripts/generar-certificado-dev.ps1) o [`.sh`](./scripts/generar-certificado-dev.sh). |
| **Base de datos Docker** | [`compose.yaml`](./compose.yaml) y `database/` (`migrations/ V001–V004`, `seeds/ S001–S004`, `seed.ps1`/`.sh`) | **Versionados**. PostgreSQL `16.8-bookworm` ligado únicamente a **`127.0.0.1:5433`** usando el secreto `secrets/db_password.txt`. |
| **Módulos de aplicación** | `backend/`, `desktop-client/`, `android-app/` | `backend/` (Java 25 + Spring Boot 3.5.7 + JDBC puro/HikariCP + suite Postman en `backend/tests/`), `desktop-client/` (Angular 22 / Ionic 9), `android-app/` (espacio reservado pendiente de PMDM, `ADR-005`). |
| **Datos y documentación** | `data/` (`valid/`, `invalid/`), `docs/`, `.github/` | Lotes sintéticos JSON, arquitectura, casos de uso, pruebas, módulos transversales y plantillas/CI de GitHub. |

### Reglas de Exclusión (`.gitignore`) y Validación Automática en CI
- **Archivos que nunca deben subir a Git:** `secrets/*.txt`, `keystore/*.p12`, `*.jks`, `*.pem`, `*.key`, `.env`, `.env.*`, `uploads/`, `logs/`, `target/`, `node_modules/`, `dist/`, `.angular/`, `application-local.*` y copias locales `*.local.postman_environment.json`.
- El workflow [`.github/workflows/repo-hygiene.yml`](./.github/workflows/repo-hygiene.yml) verifica automáticamente en cada *push* y *PR* hacia `desarrollo` y `main` que no existan secretos versionados, que `compose.yaml` no use `:latest` ni exponga PostgreSQL fuera de `127.0.0.1`, y que se conserven los archivos base requeridos.
- Para la guía detallada de arranque paso a paso, consulta [`README.md`](./README.md), [`backend/BACKEND.md`](./backend/BACKEND.md) y [`desktop-client/DESKTOP-CLIENT.md`](./desktop-client/DESKTOP-CLIENT.md).

---

## 4. Verificaciones Obligatorias Antes de Abrir o Aprobar una PR

Según los archivos modificados en tu rama, ejecuta y comprueba localmente en **PowerShell** desde la raíz del repositorio antes de pedir revisión:

```powershell
# 1. Levantar PostgreSQL (127.0.0.1:5433) y sembrar migraciones V001-V004 + seeds S001-S004
docker compose up -d
.\database\seed.ps1

# 2. Compilar y ejecutar la batería JUnit 5 del backend (unitarios, MockMvc RBAC, concurrencia e integración JDBC)
mvn -f backend\pom.xml clean test

# 3. Verificar tipos y build del cliente web/escritorio (si se tocó desktop-client/)
cd desktop-client
npm run typecheck
npm run build
cd ..

# 4. Opcional (con backend arrancado en https://127.0.0.1:8443): ejecutar suite Postman/Newman
.\scripts\run-postman-tests.ps1
```

---

## 5. Procedimiento Operativo en PowerShell

### 5.1. Clonar y configurar la identidad individual de Git
```powershell
# Clonar el repositorio oficial del equipo
git clone https://github.com/VulnFollowUp-Intermodular-DAM2/vulnfollowup.git
Set-Location .\vulnfollowup

# Configurar identidad personal SOLO para este repositorio
git config user.name "Tu Nombre y Apellido"
git config user.email "tu_correo_de_github@ejemplo.com"

# Verificar identidad configurada
git config --list --local
```

### 5.2. Cambiar a tu rama personal y vincular seguimiento remoto
```powershell
# Descargar todas las referencias remotas y limpiar ramas eliminadas en origin
git fetch --all --prune

# Cambiar a tu rama personal (trabajo/ivanna, trabajo/mateo o trabajo/sergio)
git checkout trabajo/ivanna

# Verificar rama activa y estado respecto al remoto
git status -sb
```

### 5.3. Al iniciar cada sesión: actualizar e incorporar `origin/desarrollo`
Antes de escribir código o documentación nueva, sincroniza tu rama personal con el remoto e integra los últimos cambios aprobados en `desarrollo` (sustituyendo `<tu_nombre>` por `ivanna`, `mateo` o `sergio`):

```powershell
# 1. Comprobar que el árbol de trabajo está limpio
git status -sb

# 2. Traer novedades del repositorio remoto
git fetch origin --prune

# 3. Actualizar tu rama personal por si hubo cambios previos en remoto
git pull --ff-only origin trabajo/<tu_nombre>

# 4. Incorporar lo integrado en desarrollo mediante merge commit
git merge origin/desarrollo
```

### 5.4. Durante la sesión: revisar diferencias y crear commits atómicos
Usa mensajes descriptivos siguiendo **Conventional Commits** (`feat`, `fix`, `docs`, `test`, `refactor`, `chore`) y respeta las reglas de codificación UTF-8 y finales de línea definidas en [`.editorconfig`](./.editorconfig) y [`.gitattributes`](./.gitattributes).

```powershell
# 1. Revisar SIEMPRE qué archivos han cambiado o son nuevos
git status -sb

# 2. Inspeccionar línea por línea los cambios sin preparar
git diff

# 3. Añadir archivos concretos (preferible frente a git add .)
git add ruta/al/archivo1 ruta/al/archivo2

# 4. Verificar qué quedó en staging y confirmar que NO hay secrets/*.txt, keystore/*.p12, .env, uploads/, target/ ni dist/
git diff --cached

# 5. Crear el commit
git commit -m "tipo(alcance): descripción breve y clara del cambio"
```

### 5.5. Al terminar cada sesión: subir cambios a tu rama personal
```powershell
git push origin trabajo/<tu_nombre>
```

### 5.6. Resolver conflictos sin sobrescribir trabajo de compañeros
Si al ejecutar `git merge origin/desarrollo` aparece un conflicto (`CONFLICT`):

```powershell
# 1. Ver qué archivos tienen conflicto
git status -sb

# 2. Abrir los archivos indicados y resolver manualmente las marcas:
#    <<<<<<< HEAD (tus cambios)
#    =======
#    >>>>>>> origin/desarrollo (lo ya integrado en desarrollo)
#    En caso de duda funcional, coordínalo antes con el autor del cambio.
#    Si prefieres cancelar el merge temporalmente:
#    git merge --abort

# 3. Tras limpiar las marcas y validar que compila o pasa pruebas:
git diff
git add ruta/al/archivo_resuelto
git commit -m "merge: integrar origin/desarrollo resolviendo conflicto en <archivo>"
```

### 5.7. Abrir y revisar Pull Requests (`trabajo/*` → `desarrollo`)
1. Asegúrate de haber integrado `origin/desarrollo` en tu rama, pasado las verificaciones de la Sección 4 y subido tus cambios (`git push`).
2. En GitHub, abre una **Pull Request**:
   - **Base**: `desarrollo` ← **Compare**: `trabajo/ivanna`, `trabajo/mateo` o `trabajo/sergio`.
3. Completa la plantilla [`.github/pull_request_template.md`](./.github/pull_request_template.md) y asigna al **Reviewer** correspondiente (Mateo ↔ Ivanna en backend/código; Ivanna o Mateo para `trabajo/sergio`).
4. **Cómo revisar localmente la PR de un compañero en PowerShell** (ejemplo revisando `trabajo/<autor>`):
   ```powershell
   git fetch origin --prune
   git checkout trabajo/<autor>
   git pull --ff-only origin trabajo/<autor>

   # Ejecutar comprobaciones locales según los cambios (backend, DB, frontend o Postman)
   mvn -f backend\pom.xml clean test

   # Volver a tu rama personal al terminar
   git checkout trabajo/<tu_nombre>
   ```
5. Si las pruebas locales y el check automático `Repository Hygiene & Compose Validation` (`repo-hygiene.yml`) están en verde, aprueba la PR en GitHub y pulsa **Merge pull request** (**Create a merge commit**). **No elimines la rama**.

### 5.8. Actualizar tu rama personal tras una integración en `desarrollo`
Cuando cualquier PR del equipo entre en `desarrollo`, sincroniza tu rama local y remota:

```powershell
git checkout trabajo/<tu_nombre>
git fetch origin --prune
git merge origin/desarrollo
git push origin trabajo/<tu_nombre>
```

### 5.9. Paso a `main` y etiquetado de hitos estables
Cuando `desarrollo` alcance un hito estable y verificado conjuntamente:
1. Abrir una Pull Request en GitHub con **Base**: `main` ← **Compare**: `desarrollo`.
2. Tras la revisión y aprobación cruzada, integrar con **Create a merge commit**.
3. Etiquetar el hito en `main` desde PowerShell (por ejemplo, siguiendo el formato `v0.6.0-hito-seguimiento` o `v1.0.0`):
   ```powershell
   git checkout main
   git pull --ff-only origin main
   git tag -a vX.Y.Z -m "Hito X: descripción del estado estable entregado"
   git push origin vX.Y.Z
   git checkout trabajo/<tu_nombre>
   ```

---

## 6. Cadencia de Trabajo, Reuniones y Seguimiento

- **Reuniones periódicas cada 6 días:** Todo el equipo (Ivanna, Mateo y Sergio) se reúne cada **6 días** para hacer una **revisión completa de todas las ramas** (`main`, `desarrollo` y las tres `trabajo/*`), **actualizar todos los repositorios en local** (`git fetch --all --prune` y sincronización con `origin/desarrollo`) y definir las indicaciones y reparto del siguiente bloque de trabajo.
- **Inicio de cada sesión:** `git fetch origin --prune` + `git merge origin/desarrollo`.
- **Durante la sesión:** Commits pequeños, atómicos y probados localmente antes de preparar el commit.
- **Fin de cada sesión:** `git push` a la rama personal para mantener respaldo remoto actualizado.
- **Integración y revisión:** Abrir PR hacia `desarrollo` al cerrar cada tarea comprobable, aplicando las revisiones cruzadas (Mateo ↔ Ivanna; Ivanna o Mateo para Sergio) y las plantillas de Issues en `.github/ISSUE_TEMPLATE/` (`bug.md`, `feature.md`, `documentation.md`).
- **Planificación detallada:** Consulta los entregables por semana y hito en [`docs/planning/weekly-workflow.md`](./docs/planning/weekly-workflow.md).
