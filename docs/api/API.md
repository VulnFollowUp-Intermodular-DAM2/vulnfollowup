# Documentación de la API REST (`docs/api/`)

## Propósito
Reúne la especificación de los endpoints HTTP/JSON, contratos de datos e ingesta masiva expuestos por el backend Java (`backend/`) sobre HTTPS (`8443`) y consumidos tanto por `desktop-client/` como por `android-app/` (`ADR-001`).

## Documentación Disponible y Enlaces Relacionados
- [**`json-import-format.md`**](./json-import-format.md): contratos de entrada JSON (`providers.json`, `assets.json`, `vulnerabilities_valid.json`), reglas CVSS v3.1/v4.0, atomicidad de rollback e inventario de datasets en `data/`.
- [**`../architecture/use-cases-and-flows.md`**](../architecture/use-cases-and-flows.md): especificación de los casos de uso (`CU-01` a `CU-09`) y diagramas vectoriales `.svg` de flujo y secuencia.
- [**`../architecture/user-role-model.md`**](../architecture/user-role-model.md): matriz de autorización RBAC (`ADMIN`, `ANALYST`, `VIEWER`) por verbo HTTP y endpoint de los 12 controladores REST.
- [**`../testing/test-plan-core.md`**](../testing/test-plan-core.md): plan de pruebas manuales (`CP-AUTH` a `CP-IMP`) y ejemplos reproducibles con `curl.exe -k`.
- [**`../../backend/tests/BACKEND-TESTS.md`**](../../backend/tests/BACKEND-TESTS.md): suite automatizada Postman / Newman (`53` peticiones) sobre `https://127.0.0.1:8443/api/v1`.
- [**`../../backend/BACKEND.md`**](../../backend/BACKEND.md): guía técnica de arranque, parámetros XML/XSD y listado completo de rutas REST.
