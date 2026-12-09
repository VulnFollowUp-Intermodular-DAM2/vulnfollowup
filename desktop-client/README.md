# Cliente Web / Escritorio (`desktop-client/`)

## Propósito
Aplicación cliente desarrollada con **Angular 22**, **Ionic 9** y **TypeScript 6** (componentes *standalone*) para operar **VulnFollowUp** contra la API REST Java.

## Reglas de Arquitectura y Seguridad
- **Punto de entrada único (`ADR-001`):** se comunica exclusivamente con `backend/` mediante `https://localhost:8443/api/v1` (definido en `src/environments/environment.ts` y `environment.development.ts`).
- **Sin acceso a BD:** nunca conecta directamente con PostgreSQL ni incluye secretos en el código.
- **Control de acceso (`ADR-002`):** `AuthService`, `authInterceptor` y `authGuard` / `roleGuard` gestionan la sesión por pestaña (`sessionStorage`) y ocultan o bloquean acciones de escritura al rol `VIEWER`, delegando la validación obligatoria siempre en el servidor Java.

## Estructura Principal
```text
desktop-client/
├── angular.json
├── ionic.config.json
├── package.json
├── tsconfig.json / tsconfig.app.json
└── src/
    ├── environments/        # URL base HTTPS 8443 (sin secretos)
    ├── theme/               # Paleta corporativa Ionic
    └── app/
        ├── core/            # AuthService, authInterceptor, authGuard / roleGuard
        ├── models/          # Interfaces TypeScript alineadas con DTOs record Java 25
        ├── services/        # Servicios HTTP, multipart/form-data, SSE EventSource y Blob
        └── pages/           # LoginPage y ActivosPage (Inventario CRUD + filtro)
```

## Requisitos e Instalación (PowerShell)
Requisitos: **Node.js 24+** y **npm 11+**.

```powershell
cd desktop-client
npm install
```

> **Nota sobre certificado HTTPS autofirmado en desarrollo:**
> El backend expone la API en `https://localhost:8443`. Antes de iniciar sesión por primera vez desde el navegador en `http://localhost:4200`, abre `https://localhost:8443/api/v1/health` en una pestaña y acepta el certificado local de desarrollo (de lo contrario las peticiones XHR/Fetch fallarán con estado `0`).

## Arranque y Verificación Local (PowerShell)
```powershell
# Servidor de desarrollo (http://localhost:4200 -> API https://localhost:8443/api/v1)
npm start

# Verificación estricta de tipos TypeScript
npm run typecheck

# Compilación de producción en dist/ (excluido de Git)
npm run build
```
