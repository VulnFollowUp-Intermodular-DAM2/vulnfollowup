## 1. Qué cambia y por qué
<!-- Describe de forma clara los cambios incluidos en esta Pull Request y el motivo o Issue relacionado (ej. Closes #12). -->
- **Issue relacionado**: #
- **Resumen del cambio**: 

## 2. Cómo se probó
<!-- Indica los pasos o comandos ejecutados localmente para verificar que el cambio funciona correctamente. -->
- [ ] Revisión previa con `git status -sb` y `git diff --cached` (sin archivos `.env`, secretos ni artefactos locales).
- [ ] Validación funcional en el entorno local.
- **Pasos de prueba ejecutados**:
  1. 
  2. 

## 3. Impacto en API, base de datos o configuración
<!-- Marca las opciones que correspondan y detalla si el compañero debe ejecutar algún paso tras integrar. -->
- [ ] **Sin impacto** en contratos de API, esquema SQL ni variables de entorno.
- [ ] **API REST (`backend/`)**: nuevos endpoints o cambios en DTOs documentados en `docs/api/`.
- [ ] **Base de datos (`database/`)**: añade nueva migración `V00X__*.sql` o semilla `S00X__*.sql`.
- [ ] **Configuración / Docker**: actualiza `.env.example` o `compose.yaml`.

## 4. Evidencias (cuando corresponda)
<!-- Adjunta capturas de pantalla, salida de terminal en PowerShell o fragmentos JSON de respuesta si aplica. -->

## 5. Pendientes o limitaciones
<!-- Indica qué queda fuera del alcance de esta PR o qué se abordará en un Issue posterior. -->
- 

---
> **Recordatorio para el revisor**: Integrar mediante **Merge pull request (Create a merge commit)** y **NO eliminar la rama** tras la integración.
