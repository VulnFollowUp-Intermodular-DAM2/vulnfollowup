# Flujos de Integración Continua (`.github/workflows/`)

## 1. Comprobación Activa Actual (`repo-hygiene.yml`)

Dado que el repositorio se encuentra en su fase de arranque organizativo (sin proyectos Java ni Angular inicializados aún), se ha configurado únicamente un flujo real y verificable: **`Repository Hygiene & Compose Validation`** (`repo-hygiene.yml`).

### Qué valida realmente en cada Push y Pull Request a `desarrollo` y `main`:
1. **Ausencia de archivos sensibles o locales en Git**: falla si alguien incluye accidentalmente `.env`, claves privadas (`.pem`, `.key`, `.p12`, `.pfx`), almacenes Android (`.jks`, `.keystore`), volcados (`.dump`) o configuraciones locales (`local.properties`, `application-local.*`).
2. **Integridad documental**: verifica que los archivos estructurales y normativos del repositorio siguen presentes.
3. **Validación de `compose.yaml`**: comprueba que no se usa la etiqueta `:latest`, que el puerto de PostgreSQL se vincula a `127.0.0.1` y que `docker compose --env-file .env.example config --quiet` valida correctamente la sintaxis.

### Medidas de seguridad aplicadas en el workflow:
- Permisos mínimos explícitos: `permissions: contents: read`.
- `persist-credentials: false` en `actions/checkout`.
- Referencia de acción fijada mediante hash SHA completo (`actions/checkout@11bd71901bbe5b1630ceea73d27597364c9af683 # v4.2.2`).
- Sin uso de `pull_request_target` ni exposición de secretos.

---

## 2. Plan de CI Futuro (por Hitos)

No se han añadido workflows de compilación Java ni Angular todavía para evitar checks ficticios o rotos antes de inicializar ambos proyectos. Se incorporarán progresivamente:

1. **Hito Backend (`backend-ci.yml`)**:
   - Se activará cuando exista el proyecto Java (`pom.xml` o `build.gradle`) en `backend/`.
   - Ejecutará compilación y pruebas unitarias/integración con JDK LTS fijado.
2. **Hito Frontend (`desktop-client-ci.yml`)**:
   - Se activará cuando se inicialice el proyecto Angular/Ionic en `desktop-client/`.
   - Ejecutará instalación reproducible (`npm ci`), linter y compilación TypeScript.
3. **Hito Migraciones SQL (`database-migrations-ci.yml`)**:
   - Levantará el contenedor PostgreSQL de `compose.yaml` en el runner y verificará que todos los scripts `V00X__*.sql` de `database/migrations/` y `S00X__*.sql` de `database/seeds/` se aplican sin errores.
