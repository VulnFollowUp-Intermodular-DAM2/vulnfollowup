# Política de Seguridad (`SECURITY.md`)

Este documento establece las normas de seguridad para la gestión de credenciales, secretos, datos de prueba y comunicación de incidentes en **VulnFollowUp**.

---

## 1. Gestión de Credenciales y Secretos

### 1.1. Reglas Estrictas
- **Prohibido versionar secretos**: Ningún archivo rastreado por Git puede contener contraseñas reales, tokens de acceso personal (PAT), claves de API, certificados privados (`.pem`, `.key`, `.p12`, `.pfx`) ni almacenes de claves de firma Android (`.jks`, `.keystore`).
- **Separación entre plantilla y entorno local**:
  - `.env.example` es el único archivo de variables de entorno versionado y solo contiene nombres de variables y marcadores descriptivos sin valor sensible.
  - `.env` es estrictamente local de cada desarrollador y está excluido en `.gitignore`.
- **Sin valores por defecto inseguros en Docker**: `compose.yaml` exige explícitamente que `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD` y `POSTGRES_PORT` estén definidos en `.env` mediante la sintaxis `${VARIABLE:?Error}`, impidiendo arrancar con contraseñas predecibles como `postgres` o `admin`.
- **Exposición de red mínima**: El contenedor de PostgreSQL publica su puerto exclusivamente en `127.0.0.1` (interfaz loopback local) y no incluye paneles de administración web expuestos.

### 1.2. Comprobación Previa a Cada Commit
Antes de ejecutar `git commit`, cada integrante debe revisar qué entra en el índice de Git:

```powershell
git status -sb
git diff --cached
```

Verifica que no aparezcan archivos como `.env`, `local.properties`, `application-local.*`, `*.jks`, ni volcados `.dump`.

---

## 2. Actuación ante Exposición Accidental de una Credencial

Si un secreto, contraseña o token llega a incluirse en un commit local o remoto:

1. **No reproducir el secreto**: No pegues la credencial expuesta en Issues, comentarios de Pull Request, chats ni informes.
2. **Revocar y rotar inmediatamente**:
   - Si es un token o clave de GitHub/servicio externo: revócalo de inmediato en el panel del proveedor y genera uno nuevo.
   - Si es una contraseña de base de datos local: cámbiala en `.env` y recrea las credenciales del usuario en PostgreSQL.
3. **Retirar del repositorio**:
   - Si el commit **aún no se ha subido (`git push`)**: corrige el archivo, sácalo del área de preparación con `git rm --cached <archivo>` y enmienda el commit local antes de compartirlo.
   - Si el commit **ya se subió al remoto**: un nuevo commit que borre el archivo **no elimina el secreto del historial**. Informa de inmediato al compañero para rotar la credencial afectada (darla por comprometida permanentemente) y coordinar la limpieza segura sin destruir trabajo en curso.

---

## 3. Datos de Prueba Sintéticos

- Todos los conjuntos de datos en `database/seeds/`, `data/valid/` y `data/invalid/` deben ser **100 % sintéticos**.
- No utilices nombres personales reales, correos corporativos reales, direcciones IP privadas reales de terceros ni informes de auditoría confidenciales.

---

## 4. Comunicación Privada de Incidencias de Seguridad

Si detectas una vulnerabilidad de seguridad en el código de **VulnFollowUp**, una dependencia vulnerable crítica o una fuga de credenciales:

1. **No abras un Issue público ni adjuntes detalles de explotación en una Pull Request abierta.**
2. **Canales privados de notificación**:
   - Utiliza la función **Private Vulnerability Reporting** de GitHub Security Advisories en el repositorio privado (`Security` → `Report a vulnerability`), o bien
   - Comunícalo directamente por el canal privado directo entre los dos integrantes del proyecto (`[USUARIO_GITHUB_PROPIETARIO]` y `[USUARIO_GITHUB_COMPANERO]`) y el docente responsable del módulo.
3. **Información a incluir en el aviso privado**:
   - Componente afectado (`backend`, `desktop-client`, `android-app`, `database` o configuración Docker/CI).
   - Descripción técnica del problema y pasos para reproducirlo sin incluir secretos en texto claro.
   - Propuesta de mitigación o parche.
