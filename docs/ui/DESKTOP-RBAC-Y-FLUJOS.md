# Acceso RBAC, Seguridad UI y Flujos del Cliente Web (`desktop-client/`)

Este documento recoge los acuerdos de diseño funcional, permisos por rol, manejo de errores y comportamiento de las pantallas que vamos a construir sobre **VulnFollowUp** antes de entrar al código. La idea es que sirva como referencia común en el equipo para avanzar en paralelo sin pisarnos ni improvisar sobre la marcha.

- **Stack oficial:** **Angular `22.1.8` + Ionic `9.0.15`** (`angular-standalone`, `provideIonicAngular({ mode: 'md' })`), TypeScript `~6.0.0`, Angular Signals e Ionicons `8.1.1`.
- **Documentos relacionados:** [`UI.md`](./UI.md) · [`DESKTOP-CLIENT.md`](../../desktop-client/DESKTOP-CLIENT.md) · [`user-role-model.md`](../architecture/user-role-model.md) · [`SecurityConfig.java`](../../backend/src/main/java/com/vulnfollowup/backend/config/SecurityConfig.java).
- **Punto de partida:** tanto `ActivosPage` (pensada inicialmente para validar la conexión real con HTTPS `8443`) como el primer prototipo móvil de Figma son una base de referencia. Aquí no nos atamos al diseño móvil ni a esa primera maquetación: lo mejoramos para escritorio manteniendo Ionic 9 (responsive también para móvil) y respetando el núcleo del backend que ya está validado y funcionando (`ADR-001`, `ADR-002`).

---

## 1. Cómo organizamos el código en `desktop-client/`

En `ActivosPage` acabó quedando todo mezclado en un solo componente muy largo (validaciones, avisos de rol, extracción de errores, toasts, etiquetas de severidad y modales). Para no copiar ese bloque en el resto de pantallas, antes de programar sacamos **4 piezas pequeñas y reutilizables** que nos ahorran tiempo y evitan inconsistencias:

```text
desktop-client/src/app/
├── core/
│   ├── guards/              # authGuard, guestGuard, roleGuard
│   ├── interceptors/        # authInterceptor (cabecera Basic y logout en 401)
│   ├── services/            # AuthService (signals de sesión y permisos)
│   └── utils/               # NUEVO: http-error.util.ts y helper de Toast/Alert
├── shared/                  # NUEVO: componentes Ionic reutilizables
│   ├── role-banner/         # Aviso discreto para VIEWER (solo lectura) o alcance de perfil
│   ├── status-badge/        # Pills .vfu-badge/.vfu-sev-* para CVSS, hallazgos, DORA, lotes e informes
│   └── state-box/           # Bloques uniformes de carga (IonSpinner), error con reintento y lista vacía
├── layout/                  # MainLayoutComponent (ion-split-pane + menú adaptado al rol)
├── models/                  # DTOs TypeScript alineados con los records Java 25
├── services/                # Servicios HTTP, multipart/form-data, SSE y Blob
└── pages/
    ├── login/
    ├── inicio/              # NUEVO: pantalla principal tras login (reemplaza el salto a /activos)
    ├── activos/
    ├── vulnerabilidades/
    ├── proveedores/
    ├── contratos/
    ├── hallazgos/           # Listado + detalle subdividido (remediación, evidencias, comentarios)
    ├── importaciones/       # Solo ADMIN
    ├── informes/            # PDF/CSV, métricas en vivo, SSE y descarga Blob
    └── usuarios/            # Solo ADMIN (obligatorio en la entrega final)
```

**Criterios comunes de desarrollo:**
- Todo con componentes *standalone* importados desde `'@ionic/angular'` (`ion-content`, `ion-card`, `ion-button`, `ion-select`, `ion-searchbar`, `ion-modal`, `ion-segment`, etc.), reutilizando los tokens de [`variables.scss`](../../desktop-client/src/theme/variables.scss) y las clases de [`styles.scss`](../../desktop-client/src/styles.scss).
- Todas las rutas cargadas con `loadComponent` (*lazy loading*) en `app.routes.ts`.
- Aprovechar el ancho de escritorio dentro de `ion-split-pane` (`when="lg"` y `.vfu-container` hasta `1320px`) sin perder compatibilidad con pantallas móviles (`390px`).
- `ActivosPage` ya funciona: la mantenemos operativa mientras construimos las vistas nuevas y la adaptamos a `shared/` y `http-error.util.ts` al final si encaja en el calendario.

---

## 2. Acceso, visibilidad por rol y matriz de rutas

La línea de diseño que vamos a seguir es **limpia y basada en mínimo privilegio**:

1. **Ocultar en lugar de deshabilitar:** si una acción o sección del menú no corresponde al rol del usuario, **no la mostramos** (usamos `@if` en Angular). Así la interfaz se ve limpia, profesional y pensada para cada perfil, sin botones muertos que confundan.
2. **Única excepción informativa:** dentro de la doble verificación de una remediación en `/hallazgos/:id`, cuando un `ADMIN` o `ANALYST` mira una remediación que **él mismo creó**, ocultamos el botón `Verificar y cerrar` y dejamos únicamente la etiqueta **`Pendiente de verificación`** (concisa y sin redundancias).
3. **La seguridad real sigue en el servidor (`ADR-002`):** ocultar botones mejora la usabilidad, pero `SecurityConfig.java` sigue siendo quien valida cada petición. Si un usuario escribe manualmente en la barra del navegador una ruta no permitida, `roleGuard` lo redirige a `/inicio` mostrando un *toast* genérico (**`Acceso restringido`** o **`Acceso no permitido`**), sin indicar nunca qué rol hace falta.

### Matriz de rutas web y menú lateral (`MainLayoutComponent`)

| Ruta | Guarda | Visible en menú | `ADMIN` | `ANALYST` | `VIEWER` |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `/login` | `guestGuard` | Público | Inicia sesión → `/inicio` | Inicia sesión → `/inicio` | Inicia sesión → `/inicio` |
| `/inicio` | `authGuard` | Todos *(ruta inicial)* | KPIs + Alertas DORA + accesos según rol | KPIs + Alertas DORA + accesos técnicos | KPIs + Alertas DORA en solo lectura |
| `/activos` | `authGuard` | Todos | Ver, crear, editar y baja lógica | Ver y editar (`PUT`) | Solo lectura |
| `/hallazgos` y `/hallazgos/:id` | `authGuard` | Todos | Ver, crear, asignar/reasignar/liberar, tomar, estados, remediación, evidencias, comentarios y verificar a otro | Ver, crear *(sin asignar a terceros)*, tomar si está libre, estados, remediación, evidencias, comentarios y verificar a otro | Solo lectura |
| `/vulnerabilidades` | `authGuard` | Todos | Ver y alta manual CVSS | Solo lectura | Solo lectura |
| `/proveedores` | `authGuard` | Todos | Ver, crear, editar y baja lógica | Solo lectura | Solo lectura |
| `/contratos` | `authGuard` | Todos | Ver, crear, editar, baja lógica y alertas DORA | Solo lectura y alertas DORA | Solo lectura y alertas DORA |
| `/importaciones` | `authGuard` + `roleGuard(['ADMIN'])` | **Solo `ADMIN`** | Subir JSON, historial y detalle de rollback | Bloqueado → `/inicio` | Bloqueado → `/inicio` |
| `/informes` | `authGuard` | Todos | Solicitar PDF/CSV, métricas, SSE y descargar | Solicitar PDF/CSV, métricas, SSE y descargar | Ver métricas, listado y descargar |
| `/usuarios` | `authGuard` + `roleGuard(['ADMIN'])` | **Solo `ADMIN`** | Listar, crear, editar rol/datos y baja lógica | Bloqueado → `/inicio` | Bloqueado → `/inicio` |

**Cambios de navegación asociados:**
- La ruta inicial tras el login pasa de `/activos` a **`/inicio`**. Esto se actualiza en `app.routes.ts` (ruta `''` y comodín `'**'`), `LoginPage`, `guestGuard` y el *fallback* de `roleGuard`.
- En `AuthService` añadimos helpers legibles para las plantillas (por ejemplo `canCrearVulnerabilidades()`, `canManageSge()`, `canSolicitarInformes()`, `canAsignarHallazgos()` y `canGestionarUsuarios()`), evitando repetir comparaciones de strings por todo el HTML.

---

## 3. Reglas globales de seguridad en cliente y manejo de errores HTTP

La aplicación debe ser sencilla para quien la usa, pero **la prioridad es no filtrar información sensible ni dejar estados incoherentes**:

| Código HTTP | Situación real | Cómo responde el cliente web |
| :---: | :--- | :--- |
| **`0`** | Backend apagado o certificado TLS local (`8443`) no aceptado. | Aviso claro de conexión HTTPS con enlace de comprobación a `https://localhost:8443/api/v1/health` (sin detalles internos). |
| **`400`** | Datos inválidos (`@Valid`, JSON malformado, IP/fechas incorrectas, *Path Traversal*). | Mensaje de validación junto al formulario o modal para que el usuario corrija el dato. |
| **`401`** | Credenciales incorrectas, cuenta inactiva o sesión inválida. | En login: mensaje genérico (*"Credenciales incorrectas o cuenta inactiva"*). En rutas privadas: cierre de sesión automático vía `authInterceptor` (y también desde el *stream* SSE) y vuelta a `/login`. |
| **`403`** | Acción o ruta no autorizada para el perfil actual. | *Toast* genérico (**`Acceso restringido`** / **`Acceso no permitido`**) sin expulsar la sesión ni revelar qué rol se exige. |
| **`409`** | Duplicado (`email`, `nombreUsuario`, `cveId`, `cifNif`, código, par activo-vuln), transición ilegal, remediación ya verificada, autoverificación, hallazgo ya tomado por otro analista o autobloqueo de `ADMIN`. | Mostrar el motivo funcional seguro dentro de la pantalla o modal y refrescar los datos si hace falta (por ejemplo cuando otro analista tomó antes el hallazgo). |
| **`413`** | Fichero por encima del límite de **`10 MB`** (`application.properties`). | Aviso claro indicando el tamaño máximo permitido (`10 MB`). |
| **`429`** | Cola de informes llena (`ArrayBlockingQueue(5)`). | Aviso temporal indicando que el servicio de informes está ocupado y que puede reintentarse en unos segundos, sin bloquear la vista. |

**Otras salvedades de seguridad en frontend:**
- **Cero fuga de rutas internas:** en Evidencias mostramos el nombre saneado del fichero, tipo MIME, tamaño, autor, fecha y `hashSha256`, **no** rutas físicas absolutas del servidor que pudieran venir en `rutaAlmacenamiento`.
- **Anti-XSS:** todo texto introducido por usuarios (comentarios, títulos de informe, nombres de archivo, `detallesError`) se pinta siempre con interpolación segura `{{ }}` de Angular, nunca con `innerHTML`.
- **Limpieza de sesión y memoria:** al hacer `logout()` o recibir un `401`, además de borrar `sessionStorage` (`vfu_auth_user` y `vfu_auth_header`), se limpian estados en memoria y se cancelan suscripciones abiertas (SSE o *polling*) mediante `DestroyRef`.
- **Subida segura de ficheros:** antes de enviar un `FormData`, comprobar en cliente que el archivo no está vacío, que no supera **`10 MB`** y (en `/importaciones`) que tiene extensión `.json`. **No** fijar `Content-Type` manualmente en peticiones multipart.
- **Evitar dobles envíos:** deshabilitar el botón de envío mientras `guardando()` esté activo en cada formulario.

---

## 4. Flujos y diseño funcional de los módulos asignados

### 4.1. `/inicio` — Pantalla principal (`Inicio`)
Primera pantalla tras iniciar sesión, pensada para dar una foto rápida de la situación sin saturar:
- **Resumen operativo:** tarjetas KPI con hallazgos agrupados por estado (`ABIERTO`, `EN_REVISION`, `EN_REMEDIACION`, `RESUELTO`) usando `HallazgosService.listar()`, y contador de activos críticos (`ActivosService.listar('CRITICA')`).
- **Alertas DORA (solo lectura):** bloque con contratos `VENCIDO` y `PROXIMO_A_VENCER` (`ContratosService.obtenerAlertasDora(30)`) con enlace directo a `/contratos`.
- **Hallazgos prioritarios:** lista breve de los más urgentes o críticos para abrir su detalle `/hallazgos/:id` con un clic.
- **Accesos directos adaptados al rol:** solo aparecen botones hacia secciones que el perfil puede usar (por ejemplo, `Importación JSON` y `Usuarios y Roles` solo para `ADMIN`).

### 4.2. `/importaciones` — Ingesta masiva JSON (`ADMIN`)
Protegida con `roleGuard(['ADMIN'])` y oculta en el menú para los demás perfiles:
- **Zona de subida:** selector `.json` (`<= 10 MB`) que invoca `ImportacionesService.importarVulnerabilidades(file)` enviando el campo **`file`** en `multipart/form-data`.
- **Seguimiento asíncrono sin SSE:** al responder `202 Accepted` con estado `EN_PROCESO`, la vista activa un *polling* ligero (por ejemplo cada `1 s`) sobre `GET /api/v1/importaciones/{id}` hasta que cambie a `COMPLETADO` o `FALLIDO` (o se salga de la vista, cancelando con `DestroyRef`).
- **Historial y rollback:** tabla con `GET /api/v1/importaciones` (`id`, `nombreFichero`, `totalRegistros`, `registrosExito`, `registrosError`, `estado`, fechas). Cuando un lote queda en `FALLIDO`, permite abrir un panel/modal legible con `detallesError` explicando qué registro provocó el rollback atómico.

### 4.3. `/informes` — Generación concurrente PDF/CSV y SSE
- **Formulario de solicitud (solo `ADMIN` y `ANALYST`):** formato (`PDF` o `CSV`), filtros opcionales (`estadoHallazgo`, `severidad`) y `titulo` (máximo `150` caracteres, alineado con `InformeService.MAX_TITULO_LEN`).
- **Métricas en tiempo real (los 3 roles):** tarjetas ligeras alimentadas por `GET /api/v1/informes/metricas` (en cola `X/5`, generando, completados, fallidos y rechazados `429`).
- **Notificación SSE y descarga `Blob`:** tras el `202 Accepted`, suscripción a `InformesService.suscribirEventos(id)` (evento `informe-listo`) con cancelación limpia en `DestroyRef`. Cuando está `COMPLETADO`, el botón **`Descargar`** (`InformesService.dispararDescargaBlob`) queda disponible para los **3 roles** (`VIEWER` incluido).
- **Listado real de informes:** para no obligar a los usuarios (especialmente `VIEWER`) a copiarse UUIDs a mano, proponemos añadir **`GET /api/v1/informes`** en backend (ver Sección 5). Mientras no esté implementado, la UI puede conservar los UUIDs generados en la sesión y ofrecer una consulta puntual por UUID.

### 4.4. Dentro de `/hallazgos/:id` — Evidencias `SHA-256` y Doble Verificación
Este bloque se acopla dentro de la vista de detalle de Mateo mediante un subcomponente aislado para que ambos podamos trabajar sin conflictos:
- **Contrato de integración con `HallazgoDetallePage`:**
  - **Entradas (`input()`):** `hallazgoId`, `hallazgoEstado`, `remediaciones`.
  - **Salidas (`output()`):** `evidenciaSubida`, `remediacionVerificada` (para que la página padre recargue el estado actualizado del hallazgo).
- **Panel de Evidencias:** listado de [`EvidenciaResponseDto`](../../desktop-client/src/app/models/evidencia.model.ts) con nombre saneado, tipo MIME, tamaño, autor, fecha y `hashSha256` con botón para **copiar al portapapeles**. Para `ADMIN` y `ANALYST`, botón `+ Adjuntar` (`EvidenciasService.subirMultipart`, campo **`archivo`**, `<= 10 MB`, `remediacionId` opcional). Cuando se añada el endpoint de descarga segura en backend (Sección 5), se incorporará también el botón `Descargar`.
- **Doble Verificación cruzada:** en cada remediación con `verificado === false`:
  - Si el usuario actual es `ADMIN` o `ANALYST` y **`remediadoPor !== currentUser.id`**, se muestra el botón **`Verificar y cerrar`** (`PATCH /api/v1/remediaciones/{id}/verificar`, sin enviar `verificadoPor` en el cuerpo; el backend usa `SecurityContextHelper`).
  - Si es el **mismo usuario** que creó la remediación, **no** se muestra el botón: solo aparece la etiqueta **`Pendiente de verificación`**.
  - Si el usuario es `VIEWER`, no se muestra ningún botón de acción.

### 4.5. `/usuarios` — Gestión de Usuarios y Roles (`ADMIN`)
Módulo **obligatorio para la entrega final** y completamente exclusivo de `ADMIN` (protegido con `roleGuard(['ADMIN'])` y oculto en el menú para `ANALYST` y `VIEWER`):
- **Listado:** tabla con `id`, `nombreUsuario`, `email`, `rol` y estado (`Activo` / `Inactivo`), con búsqueda y filtro por rol/estado (**sin** exponer nunca `passwordHash`).
- **Alta y edición:** modal para crear usuario (exigiendo contraseña inicial con política mínima, hasheada en backend con `BCryptPasswordEncoder(12)`) o editar `nombreUsuario`, `email` y `rol` (**sin** precargar contraseñas al editar). Validación de unicidad de `email` y `nombreUsuario` (`409 Conflict`).
- **Baja lógica obligatoria (`activo = FALSE`):** **nunca** se borran usuarios físicamente de PostgreSQL para preservar la trazabilidad histórica y las claves foráneas de auditoría (`hallazgos`, `remediaciones`, `comentarios`, `evidencias`, `importaciones_lote`).
- **Protección anti-autobloqueo:** un `ADMIN` no puede desactivarse a sí mismo ni quitarse el rol `ADMIN` si es el último administrador activo (`409 Conflict`). En la fila de su propia cuenta, se evita mostrar el botón de desactivación para prevenir errores.

---

## 5. Modelo híbrido de asignación de hallazgos y ajustes en Backend

Lo que ya entregamos en el Hito de Seguimiento (`v0.6.0-hito-seguimiento`) sigue siendo **100 % válido** y no requiere rehacer ninguna tabla ni romper los tests actuales de JUnit o Postman. Para que la aplicación sea completamente operativa, acordamos un **modelo híbrido (cola compartida SOC)** muy ligero:

- **Al crearse (`POST /api/v1/hallazgos`):** el hallazgo nace en `ABIERTO` y **`Sin asignar`** (`asignado_a = NULL`). Solo si quien lo crea es `ADMIN` puede indicar un responsable inicial; si crea un `ANALYST`, el backend ignora/no permite asignar a terceros.
- **Cuando un `ANALYST` está disponible (`"Tomar"`):** en `/hallazgos` puede filtrar por **`Sin asignar`** y pulsar **`Tomar`** sobre cualquier hallazgo libre (`PATCH /api/v1/hallazgos/{id}/tomar`). El backend resuelve su identidad con `SecurityContextHelper` y ejecuta un `UPDATE` atómico (`WHERE id = ? AND asignado_a IS NULL`): si dos analistas pulsan a la vez, solo uno se lo queda y el otro recibe `409 Conflict`. El `ANALYST` **no** puede reasignar un hallazgo a otro compañero.
- **Control del `ADMIN`:** puede **asignar, reasignar o liberar (`null`)** cualquier hallazgo (`PATCH /api/v1/hallazgos/{id}/asignacion`, exclusivo de `ADMIN`), eligiendo únicamente entre usuarios **`ADMIN` o `ANALYST` activos** (nunca `VIEWER`).
- **Ventaja de seguridad:** como el `ANALYST` solo se auto-asigna a sí mismo, no necesita consultar el listado de usuarios, por lo que **todo `/api/v1/usuarios/**` permanece exclusivo de `ADMIN`**.

### Resumen de pequeños añadidos en Backend (sin romper lo validado)

| Prioridad | Cambio mínimo en Backend | Motivo / Impacto |
| :---: | :--- | :--- |
| **Alta (80 %)** | `GET /api/v1/informes` en `InformeController` / `InformeService` | Listar los informes en memoria (`ConcurrentHashMap`, máx. 50) para que `VIEWER` y el resto puedan descargarlos sin copiar UUIDs. |
| **Alta (80 %)** | `PATCH /api/v1/hallazgos/{id}/tomar` (`ADMIN`, `ANALYST`) + `PATCH /api/v1/hallazgos/{id}/asignacion` (solo `ADMIN`) + regla específica en `SecurityConfig` **antes** del `PATCH /hallazgos/**` general + `asignadoANombre` en `HallazgoResponseDto` | Habilita la cola compartida atómica (`WHERE asignado_a IS NULL`) y el control de responsable del `ADMIN`, con 0 cambios en `V003`. |
| **Alta (80 %)** | `GET /api/v1/hallazgos` (ya existe) + buscador en UI por texto o ID | Permite listar todos los hallazgos o localizar un `#ID` concreto directamente sin crear pantallas redundantes. |
| **Final (100 %)** | `UsuarioController` + `UsuarioService` + `UsuarioDao` (`GET`, `POST`, `PUT`/`PATCH`, `DELETE` lógico — **solo `ADMIN`**) | Activa el módulo obligatorio `/usuarios` con `BCrypt(12)`, baja lógica, unicidad `409` y protección anti-autobloqueo. |
| **Final (100 %)** | `GET /api/v1/evidencias/{id}/descargar` en `EvidenciaController` / `EvidenciaService` | Descarga segura (comprobando contención en `uploads/evidencias/` anti-*Path Traversal*) de los archivos reales que ya se guardan en disco. |

---

## 6. Lista de comprobación antes de dar cada pantalla por terminada

- [ ] `npm run typecheck` y `npm run build` en verde dentro de `desktop-client/`.
- [ ] Probada contra `https://localhost:8443` con las tres cuentas sintéticas (`admin_sec`, `analyst_sec`, `viewer_sec`).
- [ ] **`VIEWER`** no ve botones de creación, edición, subida ni borrado (ni las rutas `/importaciones` ni `/usuarios` en el menú).
- [ ] **`ANALYST`** no ve `/importaciones`, `/usuarios` ni la opción de reasignar hallazgos a terceros, pero sí puede tomar hallazgos libres (`Sin asignar`).
- [ ] Intentar entrar por URL manual a una ruta restringida redirige a `/inicio` con aviso genérico (`Acceso restringido` / `Acceso no permitido`).
- [ ] En `/hallazgos/:id`, el autor de una remediación solo ve **`Pendiente de verificación`** (sin botón de autoverificación).
- [ ] Sin errores en consola ni *streams* SSE / *polling* activos tras cambiar de pantalla o cerrar sesión.
- [ ] Si se añadió código en `backend/`, `mvn -f backend\pom.xml clean test` sigue en verde junto con los nuevos tests unitarios/RBAC de las rutas incorporadas.
