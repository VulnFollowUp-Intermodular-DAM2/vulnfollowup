# Guía de Contribución (`CONTRIBUTING.md`)

Bienvenido/a al repositorio de **VulnFollowUp**. Este documento define las normas de trabajo en equipo, el flujo de ramas en Git, los comandos en **PowerShell** y los criterios de revisión entre los dos integrantes del proyecto.

---

## 1. Principios de Trabajo en Equipo

1. **Simetría de responsabilidad**: Ambos integrantes tenemos el mismo nivel técnico y compartimos la propiedad de todo el proyecto (backend, frontend, base de datos y documentación).
2. **Identidad individual en Git**: Cada desarrollador debe configurar su propio `user.name` y `user.email` antes de realizar commits. Nunca se debe trabajar con la identidad del compañero.
3. **Revisión cruzada obligatoria**: Ningún cambio entra en `desarrollo` ni en `main` mediante push directo. Todo avance se integra mediante **Pull Request (PR)** revisada y aprobada por el otro integrante.
4. **Prohibición de comandos destructivos**: Queda prohibido ejecutar `git reset --hard`, `git clean -fd`, `git push --force` (`-f`), eliminar las ramas permanentes o reescribir el historial compartido.
5. **Revisión previa a `git add .`**: Antes de preparar archivos para un commit, es obligatorio inspeccionar el estado (`git status -sb` y `git diff`) para evitar subir credenciales, configuraciones locales de IDE o artefactos compilados.

---

## 2. Estructura de Ramas Permanentes

El repositorio mantiene **exactamente cuatro ramas permanentes**:

| Rama | Propósito | Integración permitida |
| :--- | :--- | :--- |
| `main` | Versiones estables listas para demostración o entrega de hito. | Solo mediante PR desde `desarrollo` (merge commit). |
| `desarrollo` | Rama de integración continua del equipo y pruebas conjuntas. | Mediante PR desde las ramas personales `trabajo/*` (merge commit). |
| `trabajo/[MI_NOMBRE_SIN_ESPACIOS]` | Rama de trabajo personal del integrante 1. | Push directo del propio integrante y merges desde `desarrollo`. |
| `trabajo/[NOMBRE_COMPANERO_SIN_ESPACIOS]` | Rama de trabajo personal del integrante 2. | Push directo del propio integrante y merges desde `desarrollo`. |

> **Nota técnica sobre los nombres de rama en Git**:
> Git no permite los caracteres `[` ni `]` en referencias de ramas (`git check-ref-format`). En el repositorio local inicial se han creado sin corchetes (`trabajo/MI_NOMBRE_SIN_ESPACIOS` y `trabajo/NOMBRE_COMPANERO_SIN_ESPACIOS`) para no inventar datos personales. Antes del primer push al remoto, renombrad cada una con vuestro nombre real sin espacios ni tildes (por ejemplo: `git branch -m trabajo/MI_NOMBRE_SIN_ESPACIOS trabajo/ivanna`).

### Reglas de Integración
- **Merge commits (`--no-ff`)**: Las integraciones hacia `desarrollo` y `main` utilizan **merge commits** para conservar la trazabilidad exacta de las ramas permanentes.
- **No eliminar ramas permanentes**: Al cerrar una Pull Request en GitHub, **nunca** pulses el botón *Delete branch*, ya que las ramas `trabajo/*` y `desarrollo` se reutilizan durante todo el curso.
- **No usar Squash ni Rebase**: Como las ramas personales son permanentes y continúan recibiendo commits tras cada PR, usar *Squash and merge* o *Rebase and merge* causaría divergencia de historiales y conflictos repetidos en siguientes entregas.

---

## 3. Procedimiento Operativo en PowerShell

### 3.1. Clonar y configurar la identidad individual de Git
```powershell
# Clonar el repositorio privado
git clone https://github.com/[USUARIO_GITHUB_PROPIETARIO]/vulnfollowup.git
Set-Location .\vulnfollowup

# Configurar identidad personal SOLO para este repositorio
git config user.name "Tu Nombre y Apellido"
git config user.email "tu_correo_de_github@ejemplo.com"

# Verificar identidad configurada
git config --list --local
```

### 3.2. Cambiar a la rama personal y vincular su seguimiento remoto
```powershell
# Descargar todas las referencias remotas
git fetch --all --prune

# Cambiar a tu rama personal
git checkout trabajo/[MI_NOMBRE_SIN_ESPACIOS]

# Verificar en qué rama estás y su estado respecto al remoto
git status -sb
```

### 3.3. Al iniciar cada sesión: actualizar e incorporar `origin/desarrollo`
Antes de escribir código nuevo, sincroniza tu rama personal con el remoto e incorpora las novedades aprobadas en `desarrollo`:

```powershell
# 1. Comprobar que no tienes cambios a medio hacer sin guardar
git status -sb

# 2. Traer novedades del servidor remoto
git fetch origin

# 3. Actualizar tu propia rama personal por si trabajaste desde otro equipo
git pull --ff-only origin trabajo/[MI_NOMBRE_SIN_ESPACIOS]

# 4. Incorporar los cambios integrados en desarrollo mediante merge commit
git merge origin/desarrollo
```

### 3.4. Durante la sesión: revisar diferencias y crear commits por tarea
Haz commits pequeños, atómicos y con mensajes descriptivos en español o inglés consistente (ej. `feat(db): documentar convención de migraciones SQL`).

```powershell
# 1. Revisar SIEMPRE qué archivos han cambiado o son nuevos
git status -sb

# 2. Inspeccionar línea por línea los cambios realizados
git diff

# 3. Añadir archivos específicos (preferible) o usar git add . SOLO tras haber revisado git status
git add ruta/al/archivo1 ruta/al/archivo2

# 4. Verificar qué ha quedado en el área de preparación (staging) y comprobar que no hay secretos
git diff --cached

# 5. Crear el commit
git commit -m "tipo(alcance): descripción breve y clara del cambio"
```

### 3.5. Al terminar cada sesión: subir cambios a la rama personal
```powershell
git push origin trabajo/[MI_NOMBRE_SIN_ESPACIOS]
```

### 3.6. Resolver conflictos sin sobrescribir el trabajo del compañero
Si al ejecutar `git merge origin/desarrollo` aparece un conflicto (`CONFLICT`):

```powershell
# 1. Ver qué archivos tienen conflicto
git status -sb

# 2. Abrir los archivos indicados en el IDE y buscar las marcas:
#    <<<<<<< HEAD (tu cambio en tu rama personal)
#    =======
#    >>>>>>> origin/desarrollo (el cambio ya integrado en desarrollo)
# 3. Conversar con el compañero si hay duda funcional, integrando ambas partes sin borrar su lógica.
#    Si decides cancelar el merge temporalmente para consultarlo antes:
#    git merge --abort

# 4. Una vez editado el archivo y eliminadas las marcas <<<<<<<, =======, >>>>>>>:
git diff
git add ruta/al/archivo_resuelto
git commit -m "merge: integrar origin/desarrollo resolviendo conflicto en <archivo>"
```

### 3.7. Abrir y revisar Pull Requests (`trabajo/*` → `desarrollo`)
1. Asegúrate de haber incorporado `origin/desarrollo` en tu rama personal y haber subido tus cambios (`git push`).
2. En GitHub, abre una **Pull Request**:
   - **Base**: `desarrollo` ← **Compare**: `trabajo/[MI_NOMBRE_SIN_ESPACIOS]`
3. Completa todos los apartados de la plantilla `.github/pull_request_template.md` y asigna a tu compañero como **Reviewer**.
4. **Cómo revisar la PR del compañero localmente en PowerShell**:
   ```powershell
   git fetch origin
   git checkout trabajo/[NOMBRE_COMPANERO_SIN_ESPACIOS]
   git pull origin trabajo/[NOMBRE_COMPANERO_SIN_ESPACIOS]
   # Ejecutar comprobaciones locales (por ejemplo, validar compose.yaml o probar la funcionalidad)
   git checkout trabajo/[MI_NOMBRE_SIN_ESPACIOS]
   ```
5. Si todo es correcto y los checks de CI están en verde, aprueba la PR en GitHub y pulsa **Merge pull request** (**Create a merge commit**). **No elimines la rama**.

### 3.8. Actualizar la rama personal tras una integración en `desarrollo`
Cuando una PR (tuya o del compañero) se haya integrado en `desarrollo`:

```powershell
git checkout trabajo/[MI_NOMBRE_SIN_ESPACIOS]
git fetch origin
git merge origin/desarrollo
git push origin trabajo/[MI_NOMBRE_SIN_ESPACIOS]
```

### 3.9. Paso a `main` y etiquetado de una versión estable
Cuando `desarrollo` alcance un hito estable y verificado conjuntamente (cada 1–2 semanas):
1. Abrir una Pull Request en GitHub con **Base**: `main` ← **Compare**: `desarrollo`.
2. Tras la revisión del compañero y la aprobación, integrar con **Create a merge commit**.
3. Etiquetar la versión estable en `main` desde PowerShell:
   ```powershell
   git checkout main
   git pull --ff-only origin main
   git tag -a v0.1.0 -m "Hito 1: estructura base y entorno PostgreSQL reproducible"
   git push origin v0.1.0
   git checkout trabajo/[MI_NOMBRE_SIN_ESPACIOS]
   ```

---

## 4. Cadencia y Frecuencia de Trabajo

Consulta el detalle completo en [`docs/planning/weekly-workflow.md`](./docs/planning/weekly-workflow.md):
- **Inicio de cada sesión**: `git fetch` + `git merge origin/desarrollo`.
- **Durante la sesión**: Commits pequeños, coherentes y verificados por tarea.
- **Fin de cada sesión**: `git push` a la rama personal para respaldo seguro.
- **Al completar una tarea comprobable (cada 1–3 sesiones)**: Abrir PR hacia `desarrollo`.
- **Revisión del compañero**: Plazo objetivo de **24 a 48 horas**.
- **Sesión conjunta semanal**: Pruebas de integración en `desarrollo`, resolución de dudas y actualización del tablero de Issues.
- **Paso a `main`**: Al cerrar un hito estable, aproximadamente cada **1–2 semanas**.
