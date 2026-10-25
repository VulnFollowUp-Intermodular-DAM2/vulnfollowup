# Cliente Web / Escritorio (`desktop-client/`)

## Propósito
Contendrá la aplicación cliente desarrollada con **Angular / Ionic y TypeScript** para la gestión integral de **VulnFollowUp**.

## Reglas de Arquitectura
- Se comunicará **exclusivamente** con la API REST Java (`backend/`) mediante peticiones HTTP/JSON.
- **Nunca** accederá de forma directa a la base de datos PostgreSQL.
- Adaptará la interfaz según el rol autenticado (`ADMIN`, `ANALYST`, `VIEWER`), aunque la validación obligatoria de seguridad residirá siempre en el backend Java.

## Estado Actual
Carpeta preparada para inicializar el proyecto Angular/Ionic cuando se aborde el primer hito de interfaz.
