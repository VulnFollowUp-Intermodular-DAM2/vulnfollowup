# Capturas y Evidencias — Memoria Técnica Hito de Seguimiento (60–70 %)

Este directorio reúne las capturas referenciadas desde `docs/overleaf/memoria-hito-seguimiento/main.tex` mediante la macro `\evidenciafigura{...}`, protegida con `\IfFileExists` para compilar sin errores en Overleaf.

## Evidencias incluidas (Postman sobre HTTPS 8443 — datos 100 % sintéticos)

1. `1_resumenGlobal_estructuraPostman.png` — Resumen global de la colección y 52 peticiones / 55 aserciones en verde.
2. `2_loginCorrecto_sin_fugaDeContrasena.png` — `POST /api/v1/auth/login` con BCrypt y DTO sin exposición de `passwordHash`.
3. `2_import_rol_analysts_403.png` — Rechazo `403 Forbidden` al intentar importación masiva JSON con perfil `ANALYST`.
4. `3_bloqueo_RBAC.png` — Control RBAC *stateless* (`401` anónimo y `403` por rol insuficiente / `denyAll`).
5. `4_alertas_dora.png` — Detección de incumplimientos contractuales DORA en `GET /api/v1/contratos/alertas-dora`.
6. `5_importacionMasivaJson_RollBack.png` — Rollback completo a `0` inserciones en lote JSON con error semántico.
7. `6_evidencia_multipart_SHA-256.png` — Subida *multipart* de evidencia con firma criptográfica `SHA-256`.
8. `7_doble_verificacion_Cruzada.png` — Doble verificación cruzada y cierre atómico a `RESUELTO` (`200 OK`).
9. `8_informes_concurrentes_y_metricas.png` — Métricas en tiempo real del motor concurrente de informes PDF/CSV.

## Figuras opcionales / diagramas pendientes de exportación o captura final

Las siguientes figuras están enlazadas con `\IfFileExists` (si no se suben al proyecto Overleaf, muestran un recuadro informativo limpio sin romper la compilación):

- **Diagramas exportables desde los `.svg` del repositorio** (`database/diagrama-eer.svg` y `docs/architecture/diagrams/*.svg`):
  - `diagrama_capas_cerradas.png`
  - `diagrama_eer.png`
  - `secuencia_transaccion_jdbc.png`
  - `diagrama_casos_de_uso.png`
  - `flujo_importacion_json.png`
  - `flujo_hallazgos_remediacion.png`
  - `secuencia_informes_concurrentes.png`
- **Capturas de verificación final y cliente:**
  - `captura_github_network.png`
  - `captura_mvn_test_actions.png`
  - `captura_desktop_login_activos.png`
  - Logotipos institucionales opcionales en la raíz de Overleaf: `logonebrija.png`, `logoencabezado.png`.
