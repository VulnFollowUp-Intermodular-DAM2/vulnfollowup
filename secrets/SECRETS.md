# Gestión de Secretos Locales (`secrets/`)

Este directorio aloja los ficheros de credenciales que consumen tanto **Docker Compose** (`compose.yaml`) como el backend **Spring Boot** durante la fase temprana de arranque (`XMLEnvironmentPostProcessor` a partir de las rutas declaradas en `infra-config/infraestructura.xml`).

## Política de seguridad (OWASP)
- Los archivos reales `*.txt` están excluidos en `.gitignore` y **nunca** deben añadirse al control de versiones ni incluirse en el paquete final.
- En este repositorio solo se versionan este `SECRETS.md` y las plantillas `*.example` para mantener la estructura preparada y reproducible.
- En entornos de **producción** (Docker / Kubernetes), esta carpeta se sustituye por volúmenes de *Secrets* montados en solo lectura sin modificar el código fuente.

## Archivos requeridos para arrancar en local

Copia las dos plantillas eliminando la extensión `.example` y escribe únicamente tu contraseña local en una sola línea (codificación **UTF-8**):

| Archivo local (ignorado por Git) | Plantilla versionada | Uso | Requisitos |
| :--- | :--- | :--- | :--- |
| `secrets/db_password.txt` | `db_password.txt.example` | Contraseña del usuario de PostgreSQL (leída por `compose.yaml` y por el backend Java). | Con Docker: la contraseña que elijas para tu entorno local. Sin Docker: la contraseña de tu instalación local de PostgreSQL. |
| `secrets/ssl_keystore_password.txt` | `ssl_keystore_password.txt.example` | Contraseña del almacén TLS PKCS#12 (`keystore/localhost.p12`). | **Mínimo 6 caracteres** (requisito obligatorio de `keytool`). Debe coincidir con la clave usada al generar el certificado local. |

## Pasos rápidos de configuración

Desde la raíz del repositorio:

### Windows (PowerShell)
```powershell
Copy-Item secrets\db_password.txt.example secrets\db_password.txt
Copy-Item secrets\ssl_keystore_password.txt.example secrets\ssl_keystore_password.txt
```

### Linux / macOS (Bash / Zsh)
```bash
cp secrets/db_password.txt.example secrets/db_password.txt
cp secrets/ssl_keystore_password.txt.example secrets/ssl_keystore_password.txt
chmod 600 secrets/db_password.txt secrets/ssl_keystore_password.txt
```

Edita ambos archivos `.txt` sustituyendo el texto de ejemplo por tus contraseñas locales (en una sola línea y formato **UTF-8**) y verifica antes de hacer commit que Git los ignora correctamente:

```bash
git status
```

> **Nota:** Los usuarios de prueba de la aplicación (`ADMIN`, `ANALYST`, `VIEWER`) **no** se configuran en esta carpeta; se cargan en la base de datos mediante los scripts de sembrado (`database/seeds/S001__seed_roles_and_synthetic_users.sql`).
