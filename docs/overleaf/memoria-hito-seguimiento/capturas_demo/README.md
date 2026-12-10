# Capturas y Evidencias — Memoria Técnica Hito de Seguimiento (60–70 %)

Este directorio reúne las capturas, diagramas exportados e identidad visual referenciados desde `docs/overleaf/memoria-hito-seguimiento/main.tex` mediante la macro `\evidenciafigura{...}` y portada protegida con `\IfFileExists` para compilar sin errores en Overleaf.

## 1. Identidad Visual y Respaldo UI/UX Incluidos

1. `logo_vulnfollowup.jpeg` — Logotipo oficial de **VulnFollowUp** (portada).
2. `Navegacion_movil_VulnFollowUp.png` — Lámina de las 5 pantallas del flujo principal móvil (`390x844 px`, exportada de `Navegacion_movil_VulnFollowUp.pdf`).
3. `Navegacion_movil_VulnFollowUp.pdf` — Copia vectorial de respaldo del diseño UI/UX móvil.

## 2. Diagramas Vectoriales Exportados a `.png` Incluidos

4. `diagrama_eer.png` — Diagrama EER de 12 tablas y 18 relaciones (exportado de `database/diagrama-eer.svg`).
5. `diagrama_casos_de_uso.png` — Casos de Uso `CU-01` a `CU-09` (exportado de `docs/architecture/diagrams/diagrama-casos-de-uso.svg`).
6. `flujo_importacion_json.png` — Flujo de importación JSON transaccional con rollback (exportado de `docs/architecture/diagrams/flujo-importacion-json.svg`).
7. `flujo_hallazgos_remediacion.png` — Ciclo de vida de hallazgos, CVSS y doble verificación (exportado de `docs/architecture/diagrams/flujo-hallazgos-remediacion.svg`).
8. `secuencia_informes_concurrentes.png` — Secuencia concurrente PDF/CSV + SSE (exportado de `docs/architecture/diagrams/secuencia-informes-concurrentes.svg`).

## 3. Evidencias Postman Incluidas (HTTPS 8443 — Datos 100 % Sintéticos)

9. `1_resumenGlobal_estructuraPostman.png` — Resumen global de la colección (`53` peticiones en `backend/tests/`).
10. `2_loginCorrecto_sin_fugaDeContrasena.png` — `POST /api/v1/auth/login` con BCrypt y DTO sin exposición de `passwordHash`.
11. `2_import_rol_analysts_403.png` — Rechazo `403 Forbidden` al intentar importación masiva JSON con perfil `ANALYST`.
12. `3_bloqueo_RBAC.png` — Control RBAC *stateless* (`401` anónimo y `403` por rol insuficiente / `denyAll`).
13. `4_alertas_dora.png` — Detección de incumplimientos contractuales DORA en `GET /api/v1/contratos/alertas-dora`.
14. `5_importacionMasivaJson_RollBack.png` — Rollback completo a `0` inserciones en lote JSON con error semántico.
15. `6_evidencia_multipart_SHA-256.png` — Subida *multipart* de evidencia con firma criptográfica `SHA-256`.
16. `7_doble_verificacion_Cruzada.png` — Doble verificación cruzada y cierre atómico a `RESUELTO` (`200 OK`).
17. `8_informes_concurrentes_y_metricas.png` — Métricas en tiempo real del motor concurrente de informes PDF/CSV.

## 4. Figuras Opcionales Pendientes de Captura Final

Las siguientes figuras siguen protegidas con `\IfFileExists` sin romper la compilación si aún no se suben a Overleaf:
- `diagrama_capas_cerradas.png`
- `secuencia_transaccion_jdbc.png`
- `captura_github_network.png`
- `captura_mvn_test_actions.png`
- `captura_desktop_login_activos.png`
- Logotipos institucionales opcionales en la raíz de Overleaf: `logonebrija.png`, `logoencabezado.png`.
