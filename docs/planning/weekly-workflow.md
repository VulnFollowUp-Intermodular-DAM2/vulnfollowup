# Planificación y Flujo de Trabajo Semanal (`weekly-workflow.md`)

Este documento establece el ritmo de trabajo semanal, las responsabilidades compartidas y el protocolo de sincronización entre los dos integrantes de **VulnFollowUp**.

---

## 1. Ritmo de Trabajo y Cadencia Propuesta

| Momento | Acción técnica | Resultado esperado |
| :--- | :--- | :--- |
| **Al empezar cada sesión** | `git status -sb` → `git fetch origin` → `git pull --ff-only` en la rama personal → `git merge origin/desarrollo` | Rama personal sincronizada con la última integración aprobada. |
| **Durante la sesión** | Desarrollo enfocado en un único Issue; revisión con `git status` y `git diff` antes de cada `git add` | Commits pequeños, coherentes y trazables por tarea. |
| **Al terminar cada sesión** | `git push origin trabajo/[NOMBRE]` | Trabajo diario respaldado en el remoto sin bloquear al compañero. |
| **Cada 1–3 sesiones (al cerrar tarea comprobable)** | Abrir Pull Request de `trabajo/[NOMBRE]` hacia `desarrollo` | Cambio acotado, fácil de revisar y probar por el compañero. |
| **En las 24–48 h siguientes a una PR** | Revisión cruzada de código, validación funcional e integración con *merge commit* | Feedback temprano y rama `desarrollo` siempre actualizada. |
| **1 vez por semana (sesión conjunta)** | Prueba conjunta sobre `desarrollo`, revisión de bloqueos y reparto equitativo de nuevos Issues | Visión compartida del cien por cien del proyecto. |
| **Cada 1–2 semanas (al completar hito)** | Pull Request de `desarrollo` hacia `main` + etiqueta de versión (`git tag -a vX.Y.Z`) | Versión estable lista para demostración ante el equipo docente. |

---

## 2. Reparto Simétrico y Revisión Cruzada

1. **Sin silos de conocimiento**: Ambos estudiantes intervienen tanto en `backend`, `desktop-client`, `android-app` y `database` como en los módulos transversales (`english`, `ipe`, `sge`, `digitalizacion`, `sostenibilidad`).
2. **Autor ≠ Revisor**: Quien implementa una tarea (Responsable) nunca aprueba su propia Pull Request; el otro integrante actúa obligatoriamente como Revisor.
3. **Tamaño de las tareas**: Cada Issue debe poder completarse en 1 a 3 sesiones de trabajo para evitar ramas personales que diverjan durante semanas.

---

## 3. Guion de la Sesión Conjunta Semanal (30–45 min)

1. **Estado de `desarrollo` (10 min)**:
   - Actualizar `desarrollo` localmente y verificar que `compose.yaml`, migraciones y servicios levantan sin errores.
2. **Cierre de Pull Requests pendientes (10 min)**:
   - Resolver dudas de código o conflictos de integración en pantalla compartida o puesto conjunto.
3. **Evaluación de hito hacia `main` (5 min)**:
   - Decidir si el estado actual de `desarrollo` cumple los criterios para abrir PR a `main`.
4. **Planificación de la siguiente semana (15 min)**:
   - Crear o refinar Issues con las plantillas de `.github/ISSUE_TEMPLATE/`, asignando Responsable, Revisor y criterios de aceptación verificables.
