# Capturas y Evidencias — Memoria Técnica Hito de Seguimiento (60–70 %)

Este directorio reúne las capturas, diagramas exportados e identidad visual optimizados para Overleaf y referenciados desde `docs/overleaf/memoria-hito-seguimiento/main.tex` mediante `\evidenciafigura{...}` y `\IfFileExists` (**20/20 figuras + 3 logotipos verificados**, anchura máxima `1600–1800 px` para compilación rápida en el plan gratuito de Overleaf).

## 1. Identidad Visual y Respaldo UI/UX Incluidos

1. `logo_vulnfollowup.jpeg` — Logotipo oficial de **VulnFollowUp** (portada).
2. `logonebrija.png` y `logoencabezado.png` — Marca de agua en portada y cabecera institucional del **Instituto Nebrija**.
3. `Navegacion_movil_VulnFollowUp.png` — Lámina de las 5 pantallas del flujo principal móvil (`390x844 px`, exportada de `Navegacion_movil_VulnFollowUp.pdf` y optimizada a `1400 px` de ancho).
4. `Navegacion_movil_VulnFollowUp.pdf` — Copia vectorial de respaldo del diseño UI/UX móvil.

## 2. Diagramas Vectoriales Exportados a `.png` Incluidos

5. `diagrama_capas_cerradas.png` — Arquitectura interna por Capas Cerradas y arranque XML/XSD anti-XXE.
6. `diagrama_eer.png` — Diagrama EER de 12 tablas y 18 relaciones (exportado de `database/diagrama-eer.svg`).
7. `secuencia_transaccion_jdbc.png` — Secuencia transaccional JDBC explícita (`setAutoCommit(false)` / `commit` / `rollback`).
8. `diagrama_casos_de_uso.png` — Casos de Uso `CU-01` a `CU-09` (exportado de `docs/architecture/diagrams/diagrama-casos-de-uso.svg`).
9. `flujo_importacion_json.png` — Flujo de importación JSON transaccional con rollback (exportado de `docs/architecture/diagrams/flujo-importacion-json.svg`).
10. `flujo_hallazgos_remediacion.png` — Ciclo de vida de hallazgos, CVSS y doble verificación (exportado de `docs/architecture/diagrams/flujo-hallazgos-remediacion.svg`).
11. `secuencia_informes_concurrentes.png` — Secuencia concurrente PDF/CSV + SSE (exportado de `docs/architecture/diagrams/secuencia-informes-concurrentes.svg`).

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

## 4. Evidencias Técnicas Adicionales Incluidas

18. `captura_github_network.png` — Trazabilidad de ramas de trabajo y Pull Requests integradas en `desarrollo`.
19. `captura_mvn_test_actions.png` — Batería `mvn clean test` en verde (`19/19` escenarios) y workflow `repo-hygiene.yml` en GitHub Actions.
20. `captura_desktop_login_activos.png` — Vistas operativas de `desktop-client/` (`LoginPage` e inventario CRUD de `ActivosPage` conectado a HTTPS `8443`).
