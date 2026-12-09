# Estrategia y Registros de Pruebas (`docs/testing/`)

## Propósito
Almacenará los planes de prueba, casos de prueba funcionales y de seguridad, evidencias de verificación de Pull Requests y pruebas de concurrencia e importación JSON.

## Contenido Previsto y Disponible
- Casos de prueba de control de acceso para los roles `ADMIN`, `ANALYST` y `VIEWER`.
- Pruebas con lotes válidos (`data/valid/`) e inválidos (`data/invalid/`).
- Pruebas de integración entre `desktop-client`, `android-app`, `backend` y PostgreSQL.
- **Suite automatizada en Postman ([`backend/tests/`](../../backend/tests/README.md))**: colección v2.1 ([`VulnFollowUp.postman_collection.json`](../../backend/tests/VulnFollowUp.postman_collection.json)), plantilla de entorno ([`VulnFollowUp-Local.postman_environment.example.json`](../../backend/tests/VulnFollowUp-Local.postman_environment.example.json)) y ejecutor CLI con Newman ([`scripts/run-postman-tests.ps1`](../../scripts/run-postman-tests.ps1)).

