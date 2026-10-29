-- =============================================================================
-- Migración V001: Creación de tablas de Usuarios y Roles
-- =============================================================================
-- Requisitos del proyecto:
-- - Gestión de usuarios y tres roles fijos: ADMIN, ANALYST y VIEWER.
-- - Los roles se almacenan en usuarios, roles y usuario_rol.
-- - Las autorizaciones se definirán en el backend Java (sin tablas de permisos).
-- - Tipos estándar y restricciones de integridad.
-- =============================================================================

-- 1. Tabla de Roles del Sistema
CREATE TABLE IF NOT EXISTS roles (
    id SERIAL PRIMARY KEY,
    nombre VARCHAR(20) NOT NULL UNIQUE,
    descripcion VARCHAR(255),
    creado_en TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_roles_nombre CHECK (nombre IN ('ADMIN', 'ANALYST', 'VIEWER'))
);

-- Comentario descriptivo de la tabla
COMMENT ON TABLE roles IS 'Catálogo de perfiles o roles fijos de acceso al sistema VulnFollowUp';
COMMENT ON COLUMN roles.nombre IS 'Nombre del rol en mayúsculas (ADMIN, ANALYST, VIEWER)';

-- 2. Tabla de Usuarios
CREATE TABLE IF NOT EXISTS usuarios (
    id BIGSERIAL PRIMARY KEY,
    nombre_usuario VARCHAR(50) NOT NULL UNIQUE,
    email VARCHAR(120) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    creado_en TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    actualizado_en TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_usuarios_email_formato CHECK (email ~* '^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$')
);

COMMENT ON TABLE usuarios IS 'Cuentas de usuario de técnicos y administradores que acceden a la plataforma';
COMMENT ON COLUMN usuarios.password_hash IS 'Hash seguro de la contraseña generado en el backend (ej. BCrypt/Argon2)';
COMMENT ON COLUMN usuarios.activo IS 'Permite desactivar el acceso sin eliminar registros vinculados a hallazgos';

-- 3. Tabla intermedia Usuario - Rol (Relación N:M)
CREATE TABLE IF NOT EXISTS usuario_rol (
    usuario_id BIGINT NOT NULL,
    rol_id INTEGER NOT NULL,
    asignado_en TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (usuario_id, rol_id),
    CONSTRAINT fk_usuario_rol_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id) ON DELETE CASCADE,
    CONSTRAINT fk_usuario_rol_rol FOREIGN KEY (rol_id) REFERENCES roles (id) ON DELETE RESTRICT
);

COMMENT ON TABLE usuario_rol IS 'Asociación de uno o más roles a cada usuario (sin tablas de permisos granulares)';

-- 4. Índices para acelerar búsquedas habituales
CREATE INDEX IF NOT EXISTS idx_usuarios_email ON usuarios (email);
CREATE INDEX IF NOT EXISTS idx_usuarios_nombre_usuario ON usuarios (nombre_usuario);
CREATE INDEX IF NOT EXISTS idx_usuario_rol_rol_id ON usuario_rol (rol_id);

-- 5. Datos maestros iniciales: Los 3 roles obligatorios del sistema
INSERT INTO roles (nombre, descripcion)
VALUES 
    ('ADMIN', 'Administrador con acceso total, gestión de usuarios, proveedores y configuración'),
    ('ANALYST', 'Analista de seguridad para gestión de activos, vulnerabilidades, hallazgos y remediación'),
    ('VIEWER', 'Perfil de consulta, auditoría y visualización de informes (solo lectura)')
ON CONFLICT (nombre) DO NOTHING;
-- =============================================================================
-- Migración V002: Creación de tablas de Proveedores, Contratos y Activos
-- =============================================================================
-- Requisitos del proyecto:
-- - Gestión de activos corporativos a proteger.
-- - Gestión de proveedores TIC y contratos de servicio/mantenimiento.
-- - Relación de activos con su responsable (usuario), proveedor y contrato.
-- - Restricciones de integridad referencial y de dominio.
-- =============================================================================

-- 1. Tabla de Proveedores TIC
CREATE TABLE IF NOT EXISTS proveedores (
    id SERIAL PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL UNIQUE,
    cif_nif VARCHAR(20) NOT NULL UNIQUE,
    email_contacto VARCHAR(120),
    telefono_contacto VARCHAR(25),
    criticidad VARCHAR(10) NOT NULL DEFAULT 'MEDIA',
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    creado_en TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    actualizado_en TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_proveedores_criticidad CHECK (criticidad IN ('BAJA', 'MEDIA', 'ALTA', 'CRITICA')),
    CONSTRAINT chk_proveedores_email CHECK (email_contacto IS NULL OR email_contacto ~* '^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$')
);

COMMENT ON TABLE proveedores IS 'Proveedores externos de servicios TIC, licencias, soporte o infraestructura';
COMMENT ON COLUMN proveedores.criticidad IS 'Nivel de impacto del proveedor en caso de incidente (BAJA, MEDIA, ALTA, CRITICA)';

-- 2. Tabla de Contratos con Proveedores
CREATE TABLE IF NOT EXISTS contratos (
    id SERIAL PRIMARY KEY,
    proveedor_id INTEGER NOT NULL,
    codigo_referencia VARCHAR(50) NOT NULL UNIQUE,
    descripcion VARCHAR(255),
    fecha_inicio DATE NOT NULL,
    fecha_fin DATE,
    nivel_sla VARCHAR(50),
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    creado_en TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    actualizado_en TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_contratos_proveedor FOREIGN KEY (proveedor_id) REFERENCES proveedores (id) ON DELETE RESTRICT,
    CONSTRAINT chk_contratos_fechas CHECK (fecha_fin IS NULL OR fecha_fin >= fecha_inicio)
);

COMMENT ON TABLE contratos IS 'Contratos y acuerdos de nivel de servicio (SLA) vinculados a cada proveedor';
COMMENT ON COLUMN contratos.codigo_referencia IS 'Identificador contractual o de orden de compra único';
COMMENT ON COLUMN contratos.nivel_sla IS 'Descripción del acuerdo de servicio (ej. 24x7 Crítico, 8x5 Estándar)';

-- 3. Tabla de Activos a proteger
CREATE TABLE IF NOT EXISTS activos (
    id BIGSERIAL PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL,
    codigo_inventario VARCHAR(50) UNIQUE,
    tipo_activo VARCHAR(30) NOT NULL,
    direccion_ip INET,
    fqdn VARCHAR(255),
    ubicacion VARCHAR(100),
    criticidad VARCHAR(10) NOT NULL DEFAULT 'MEDIA',
    responsable_id BIGINT,
    proveedor_id INTEGER,
    contrato_id INTEGER,
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    creado_en TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    actualizado_en TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_activos_tipo CHECK (tipo_activo IN (
        'SERVIDOR',
        'ESTACION_TRABAJO',
        'DISPOSITIVO_RED',
        'BASE_DATOS',
        'APLICACION_WEB',
        'SERVICIO_CLOUD',
        'OTRO'
    )),
    CONSTRAINT chk_activos_criticidad CHECK (criticidad IN ('BAJA', 'MEDIA', 'ALTA', 'CRITICA')),
    CONSTRAINT fk_activos_responsable FOREIGN KEY (responsable_id) REFERENCES usuarios (id) ON DELETE SET NULL,
    CONSTRAINT fk_activos_proveedor FOREIGN KEY (proveedor_id) REFERENCES proveedores (id) ON DELETE SET NULL,
    CONSTRAINT fk_activos_contrato FOREIGN KEY (contrato_id) REFERENCES contratos (id) ON DELETE SET NULL
);

COMMENT ON TABLE activos IS 'Inventario de activos de hardware, software, red y servicios donde se detectan vulnerabilidades';
COMMENT ON COLUMN activos.direccion_ip IS 'Dirección IPv4 o IPv6 del activo (tipo de red nativo INET de PostgreSQL)';
COMMENT ON COLUMN activos.criticidad IS 'Importancia del activo para el negocio (BAJA, MEDIA, ALTA, CRITICA)';

-- 4. Índices para consultas y relaciones habituales
CREATE INDEX IF NOT EXISTS idx_contratos_proveedor_id ON contratos (proveedor_id);
CREATE INDEX IF NOT EXISTS idx_activos_tipo_activo ON activos (tipo_activo);
CREATE INDEX IF NOT EXISTS idx_activos_criticidad ON activos (criticidad);
CREATE INDEX IF NOT EXISTS idx_activos_responsable_id ON activos (responsable_id);
CREATE INDEX IF NOT EXISTS idx_activos_proveedor_id ON activos (proveedor_id);
CREATE INDEX IF NOT EXISTS idx_activos_contrato_id ON activos (contrato_id);
-- =============================================================================
-- Migración V003: Creación de tablas de Vulnerabilidades, CVSS y Hallazgos
-- =============================================================================
-- Requisitos del proyecto:
-- - Catálogo de vulnerabilidades con valoraciones CVSS (0.0 a 10.0).
-- - Gestión de hallazgos como la relación entre vulnerabilidad y activo.
-- - Estados de ciclo de vida del hallazgo y asignación a analistas.
-- - Restricciones de integridad y soporte para búsquedas eficientes.
-- =============================================================================

-- 1. Catálogo de Vulnerabilidades
CREATE TABLE IF NOT EXISTS vulnerabilidades (
    id BIGSERIAL PRIMARY KEY,
    cve_id VARCHAR(30) UNIQUE,
    titulo VARCHAR(200) NOT NULL,
    descripcion TEXT NOT NULL,
    vector_cvss VARCHAR(100),
    puntuacion_cvss NUMERIC(3, 1) NOT NULL,
    severidad VARCHAR(15) NOT NULL,
    publicada_en DATE,
    creado_en TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    actualizado_en TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_vulnerabilidades_cvss_rango CHECK (puntuacion_cvss >= 0.0 AND puntuacion_cvss <= 10.0),
    CONSTRAINT chk_vulnerabilidades_severidad CHECK (severidad IN (
        'INFORMATIVA',
        'BAJA',
        'MEDIA',
        'ALTA',
        'CRITICA'
    ))
);

COMMENT ON TABLE vulnerabilidades IS 'Catálogo general de vulnerabilidades de seguridad conocidas y sus puntuaciones CVSS';
COMMENT ON COLUMN vulnerabilidades.cve_id IS 'Identificador estandarizado CVE (ej. CVE-2024-3094) o código interno';
COMMENT ON COLUMN vulnerabilidades.vector_cvss IS 'Cadena de vector CVSS v3.1 (ej. CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:H/I:H/A:H)';
COMMENT ON COLUMN vulnerabilidades.puntuacion_cvss IS 'Puntuación base numérica CVSS entre 0.0 y 10.0';

-- 2. Tabla de Hallazgos (Relación Activo <-> Vulnerabilidad detectada)
CREATE TABLE IF NOT EXISTS hallazgos (
    id BIGSERIAL PRIMARY KEY,
    activo_id BIGINT NOT NULL,
    vulnerabilidad_id BIGINT NOT NULL,
    estado VARCHAR(20) NOT NULL DEFAULT 'ABIERTO',
    prioridad VARCHAR(10) NOT NULL DEFAULT 'MEDIA',
    detectado_en TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    asignado_a BIGINT,
    fecha_limite DATE,
    creado_en TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    actualizado_en TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_hallazgos_activo FOREIGN KEY (activo_id) REFERENCES activos (id) ON DELETE CASCADE,
    CONSTRAINT fk_hallazgos_vulnerabilidad FOREIGN KEY (vulnerabilidad_id) REFERENCES vulnerabilidades (id) ON DELETE RESTRICT,
    CONSTRAINT fk_hallazgos_asignado FOREIGN KEY (asignado_a) REFERENCES usuarios (id) ON DELETE SET NULL,
    CONSTRAINT chk_hallazgos_estado CHECK (estado IN (
        'ABIERTO',
        'EN_REVISION',
        'EN_REMEDIACION',
        'RESUELTO',
        'FALSO_POSITIVO',
        'RIESGO_ACEPTADO'
    )),
    CONSTRAINT chk_hallazgos_prioridad CHECK (prioridad IN ('BAJA', 'MEDIA', 'ALTA', 'URGENTE')),
    CONSTRAINT uq_hallazgo_activo_vulnerabilidad UNIQUE (activo_id, vulnerabilidad_id)
);

COMMENT ON TABLE hallazgos IS 'Instancias reales de vulnerabilidades detectadas en un activo concreto de la organización';
COMMENT ON COLUMN hallazgos.estado IS 'Ciclo de vida del hallazgo (ABIERTO, EN_REVISION, EN_REMEDIACION, RESUELTO, FALSO_POSITIVO, RIESGO_ACEPTADO)';
COMMENT ON COLUMN hallazgos.asignado_a IS 'Usuario con rol ANALYST o ADMIN responsable de gestionar el hallazgo';

-- 3. Índices para acelerar paneles, alertas y listados
CREATE INDEX IF NOT EXISTS idx_vulnerabilidades_cve_id ON vulnerabilidades (cve_id);
CREATE INDEX IF NOT EXISTS idx_vulnerabilidades_severidad ON vulnerabilidades (severidad);
CREATE INDEX IF NOT EXISTS idx_vulnerabilidades_cvss ON vulnerabilidades (puntuacion_cvss);
CREATE INDEX IF NOT EXISTS idx_hallazgos_activo_id ON hallazgos (activo_id);
CREATE INDEX IF NOT EXISTS idx_hallazgos_vulnerabilidad_id ON hallazgos (vulnerabilidad_id);
CREATE INDEX IF NOT EXISTS idx_hallazgos_estado ON hallazgos (estado);
CREATE INDEX IF NOT EXISTS idx_hallazgos_prioridad ON hallazgos (prioridad);
CREATE INDEX IF NOT EXISTS idx_hallazgos_asignado_a ON hallazgos (asignado_a);
-- =============================================================================
-- Migración V004: Creación de Remediaciones, Comentarios, Evidencias y Lotes
-- =============================================================================
-- Requisitos del proyecto:
-- - Ciclo de remediación de hallazgos con comentarios y evidencias adjuntas.
-- - Trazabilidad de archivos mediante hash SHA-256.
-- - Tabla de registro de importaciones JSON por lotes (data/valid y data/invalid).
-- - Restricciones de integridad y claves foráneas.
-- =============================================================================

-- 1. Tabla de Planes de Remediación
CREATE TABLE IF NOT EXISTS remediaciones (
    id BIGSERIAL PRIMARY KEY,
    hallazgo_id BIGINT NOT NULL,
    plan_accion TEXT NOT NULL,
    fecha_limite DATE,
    aplicada_en TIMESTAMPTZ,
    remediado_por BIGINT,
    verificado BOOLEAN NOT NULL DEFAULT FALSE,
    verificado_por BIGINT,
    verificado_en TIMESTAMPTZ,
    creado_en TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    actualizado_en TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_remediaciones_hallazgo FOREIGN KEY (hallazgo_id) REFERENCES hallazgos (id) ON DELETE CASCADE,
    CONSTRAINT fk_remediaciones_remediado_por FOREIGN KEY (remediado_por) REFERENCES usuarios (id) ON DELETE SET NULL,
    CONSTRAINT fk_remediaciones_verificado_por FOREIGN KEY (verificado_por) REFERENCES usuarios (id) ON DELETE SET NULL
);

COMMENT ON TABLE remediaciones IS 'Acciones técnicas o parches aplicados para mitigar o resolver un hallazgo';
COMMENT ON COLUMN remediaciones.verificado IS 'Indica si un segundo analista o admin ha verificado que la solución funciona';

-- 2. Tabla de Comentarios en Hallazgos
CREATE TABLE IF NOT EXISTS comentarios (
    id BIGSERIAL PRIMARY KEY,
    hallazgo_id BIGINT NOT NULL,
    usuario_id BIGINT,
    contenido TEXT NOT NULL,
    creado_en TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_comentarios_hallazgo FOREIGN KEY (hallazgo_id) REFERENCES hallazgos (id) ON DELETE CASCADE,
    CONSTRAINT fk_comentarios_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id) ON DELETE SET NULL
);

COMMENT ON TABLE comentarios IS 'Historial de notas, comunicación y discusiones técnicas asociadas a un hallazgo';

-- 3. Tabla de Evidencias (Metadatos de archivos adjuntos)
CREATE TABLE IF NOT EXISTS evidencias (
    id BIGSERIAL PRIMARY KEY,
    hallazgo_id BIGINT NOT NULL,
    remediacion_id BIGINT,
    nombre_fichero VARCHAR(255) NOT NULL,
    hash_sha256 VARCHAR(64) NOT NULL,
    tipo_mime VARCHAR(100) NOT NULL,
    ruta_almacenamiento VARCHAR(500) NOT NULL,
    tamano_bytes BIGINT NOT NULL,
    subido_por BIGINT,
    subido_en TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_evidencias_hallazgo FOREIGN KEY (hallazgo_id) REFERENCES hallazgos (id) ON DELETE CASCADE,
    CONSTRAINT fk_evidencias_remediacion FOREIGN KEY (remediacion_id) REFERENCES remediaciones (id) ON DELETE SET NULL,
    CONSTRAINT fk_evidencias_subido_por FOREIGN KEY (subido_por) REFERENCES usuarios (id) ON DELETE SET NULL,
    CONSTRAINT chk_evidencias_sha256 CHECK (hash_sha256 ~* '^[a-fA-F0-9]{64}$')
);

COMMENT ON TABLE evidencias IS 'Metadatos de capturas, logs o informes de escáner que prueban la existencia o resolución del fallo';
COMMENT ON COLUMN evidencias.hash_sha256 IS 'Hash SHA-256 para garantizar la integridad e inmutabilidad del archivo adjunto';

-- 4. Tabla de Registro de Importaciones por Lotes JSON
CREATE TABLE IF NOT EXISTS importaciones_lote (
    id BIGSERIAL PRIMARY KEY,
    nombre_fichero VARCHAR(255) NOT NULL,
    total_registros INTEGER NOT NULL DEFAULT 0,
    registros_exito INTEGER NOT NULL DEFAULT 0,
    registros_error INTEGER NOT NULL DEFAULT 0,
    estado VARCHAR(20) NOT NULL DEFAULT 'EN_PROCESO',
    detalles_error TEXT,
    ejecutado_por BIGINT,
    iniciado_en TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    finalizado_en TIMESTAMPTZ,
    CONSTRAINT fk_importaciones_ejecutado_por FOREIGN KEY (ejecutado_por) REFERENCES usuarios (id) ON DELETE SET NULL,
    CONSTRAINT chk_importaciones_estado CHECK (estado IN ('EN_PROCESO', 'COMPLETADO', 'PARCIAL', 'FALLIDO')),
    CONSTRAINT chk_importaciones_contadores CHECK (
        total_registros >= 0 AND 
        registros_exito >= 0 AND 
        registros_error >= 0 AND
        (registros_exito + registros_error) <= total_registros
    )
);

COMMENT ON TABLE importaciones_lote IS 'Historial y control de lotes JSON importados masivamente en el backend Java';

-- 5. Índices para acelerar consultas y vistas
CREATE INDEX IF NOT EXISTS idx_remediaciones_hallazgo_id ON remediaciones (hallazgo_id);
CREATE INDEX IF NOT EXISTS idx_comentarios_hallazgo_id ON comentarios (hallazgo_id);
CREATE INDEX IF NOT EXISTS idx_evidencias_hallazgo_id ON evidencias (hallazgo_id);
CREATE INDEX IF NOT EXISTS idx_evidencias_remediacion_id ON evidencias (remediacion_id);
CREATE INDEX IF NOT EXISTS idx_importaciones_estado ON importaciones_lote (estado);
CREATE INDEX IF NOT EXISTS idx_importaciones_ejecutado_por ON importaciones_lote (ejecutado_por);
-- =============================================================================
-- VulnFollowUp - Script Maestro de Sembrado de Datos de Prueba (seed.sql)
-- =============================================================================
-- CU1 / Sembrado de Datos e Inicialización de Entorno Local
-- Cumplimiento de requisitos del proyecto:
-- 1. Idempotente: Diseñado con transacciones y sentencias ON CONFLICT para
--    permitir múltiples ejecuciones sin duplicados ni errores de clave única.
-- 2. Usuarios con contraseñas cifradas (BCrypt coste 12) para los roles
--    ADMIN, ANALYST y VIEWER.
-- 3. Proveedores TIC del sector financiero (SGE / DORA) incluyendo:
--    - HostingSur S.L. (Criticidad ALTA, vinculado a API de pagos, revisión Marzo).
--    - CloudSecure Iberia S.A. (Revisión vencida / En riesgo DORA).
-- 4. Inventario de 10 activos tecnológicos (API de pagos, Core Banking, Base de
--    datos de clientes, Pasarela Bizum/SEPA, Firewall, etc.).
-- 5. Catálogo de vulnerabilidades con valoraciones CVSS v3.1 y hallazgos
--    cubriendo todos los estados (ABIERTO, EN_REVISION, EN_REMEDIACION,
--    RESUELTO, FALSO_POSITIVO, RIESGO_ACEPTADO) y severidades (INFORMATIVA a CRITICA),
--    destacando VFU-0012 (CVSS 9.8 Crítica en API de pagos).
-- 6. Planes de remediación, comentarios técnicos y evidencias criptográficas SHA-256.
--
-- Credenciales sintéticas de acceso de prueba:
-- +---------------+-------------------------------+---------------------+---------+
-- | Usuario       | Correo                        | Contraseña (Plano)  | Rol     |
-- +---------------+-------------------------------+---------------------+---------+
-- | admin_sec     | admin@vulnfollowup.local      | Admin#Vuln2026!     | ADMIN   |
-- | analyst_sec   | analyst@vulnfollowup.local    | Analyst#Vuln2026!   | ANALYST |
-- | viewer_sec    | viewer@vulnfollowup.local     | Viewer#Vuln2026!    | VIEWER  |
-- | analyst_ops   | analyst.ops@vulnfollowup.local| Analyst#Ops2026!    | ANALYST |
-- | admin_backup  | backup.admin@vulnfollowup.local| Admin#Backup2026!  | ADMIN   |
-- +---------------+-------------------------------+---------------------+---------+
-- =============================================================================

BEGIN;

-- -----------------------------------------------------------------------------
-- 1. ROLES Y USUARIOS
-- -----------------------------------------------------------------------------

-- Catálogo de roles base
INSERT INTO roles (nombre, descripcion)
VALUES 
    ('ADMIN', 'Administrador con acceso total, gestión de usuarios, proveedores y configuración'),
    ('ANALYST', 'Analista de seguridad para gestión de activos, vulnerabilidades, hallazgos y remediación'),
    ('VIEWER', 'Perfil de consulta, auditoría y visualización de informes (solo lectura)')
ON CONFLICT (nombre) DO UPDATE
SET descripcion = EXCLUDED.descripcion;

-- Usuarios de prueba con hash BCrypt
INSERT INTO usuarios (nombre_usuario, email, password_hash, activo)
VALUES
    ('admin_sec', 'admin@vulnfollowup.local', '$2b$12$nNERLuacT2OE2lj3JRRjwedRxPxlGo49FNcNLtb37s7XRO5C86nHi', TRUE),
    ('analyst_sec', 'analyst@vulnfollowup.local', '$2b$12$kOReptRMxWH4NKyRx8NnVePf74aP8XfT.JcTVWaihe7p8OqKLp.ga', TRUE),
    ('viewer_sec', 'viewer@vulnfollowup.local', '$2b$12$tI/0OSQE8L66uP.7ciX1NeZvcGYRJsRU6F.efmbKykdMG.w97f3ge', TRUE),
    ('analyst_ops', 'analyst.ops@vulnfollowup.local', '$2b$12$n8rvy6MsERer8Gqk7X8Y1O2296ACaSPbdX8TAD2vqT2rm8E3H4TGm', TRUE),
    ('admin_backup', 'backup.admin@vulnfollowup.local', '$2b$12$OT41yLWIiYehMXf.JtG.CeB5wuwRL5XKwk8ZlzIW03ANj2vn0G7vy', TRUE)
ON CONFLICT (nombre_usuario) DO UPDATE
SET email = EXCLUDED.email,
    password_hash = EXCLUDED.password_hash,
    activo = EXCLUDED.activo,
    actualizado_en = CURRENT_TIMESTAMP;

-- Asignación de roles
INSERT INTO usuario_rol (usuario_id, rol_id)
SELECT u.id, r.id
FROM usuarios u
JOIN roles r ON (
    (u.nombre_usuario = 'admin_sec'    AND r.nombre = 'ADMIN') OR
    (u.nombre_usuario = 'analyst_sec'  AND r.nombre = 'ANALYST') OR
    (u.nombre_usuario = 'viewer_sec'   AND r.nombre = 'VIEWER') OR
    (u.nombre_usuario = 'analyst_ops'  AND r.nombre = 'ANALYST') OR
    (u.nombre_usuario = 'admin_backup' AND r.nombre = 'ADMIN')
)
ON CONFLICT (usuario_id, rol_id) DO NOTHING;

-- -----------------------------------------------------------------------------
-- 2. PROVEEDORES TIC Y CONTRATOS (Módulo SGE / DORA)
-- -----------------------------------------------------------------------------

INSERT INTO proveedores (nombre, cif_nif, email_contacto, telefono_contacto, criticidad, activo)
VALUES
    ('HostingSur S.L.', 'B-98765432', 'contacto@hostingsur.ejemplo.es', '+34 954 112 233', 'ALTA', TRUE),
    ('CloudSecure Iberia S.A.', 'A-12345678', 'soporte@cloudsecure-iberia.ejemplo.es', '+34 912 345 678', 'ALTA', TRUE),
    ('CoreBanking Solutions España S.L.', 'B-87654321', 'core@corebanking-solutions.ejemplo.es', '+34 933 456 789', 'CRITICA', TRUE),
    ('PayNet Gateway Services B.V.', 'N-45678901', 'compliance@paynet-gateway.ejemplo.nl', '+31 20 123 4567', 'CRITICA', TRUE),
    ('Securitas Cyber Defense S.A.', 'A-56789012', 'soc@securitas-cyber.ejemplo.es', '+34 911 223 344', 'MEDIA', TRUE),
    ('Datacenter Madrid Sur S.A.', 'A-67890123', 'infra@datacentermadrid.ejemplo.es', '+34 910 887 766', 'BAJA', TRUE)
ON CONFLICT (cif_nif) DO UPDATE
SET nombre = EXCLUDED.nombre,
    email_contacto = EXCLUDED.email_contacto,
    telefono_contacto = EXCLUDED.telefono_contacto,
    criticidad = EXCLUDED.criticidad,
    activo = EXCLUDED.activo,
    actualizado_en = CURRENT_TIMESTAMP;

INSERT INTO contratos (proveedor_id, codigo_referencia, descripcion, fecha_inicio, fecha_fin, nivel_sla, activo)
VALUES
    (
        (SELECT id FROM proveedores WHERE cif_nif = 'B-98765432'),
        'CTR-2025-HOST-001',
        'Alojamiento Cloud API de pagos - Revisión DORA programada para marzo',
        '2025-03-01',
        '2027-03-31',
        '24x7 99.95% - Alta Disponibilidad Tier III',
        TRUE
    ),
    (
        (SELECT id FROM proveedores WHERE cif_nif = 'A-12345678'),
        'CTR-2024-CSEC-002',
        'Servicios cloud preproducción - ALERTA DORA: Revisión y contrato vencidos (Proveedor en riesgo)',
        '2024-01-15',
        '2026-02-28',
        '8x5 Soporte Básico (Caducado)',
        TRUE
    ),
    (
        (SELECT id FROM proveedores WHERE cif_nif = 'B-87654321'),
        'CTR-2025-CORE-003',
        'Soporte L3 y mantenimiento del motor transaccional bancario',
        '2025-01-01',
        '2027-12-31',
        '24x7 99.99% Misión Crítica - Respuesta < 15 min',
        TRUE
    ),
    (
        (SELECT id FROM proveedores WHERE cif_nif = 'N-45678901'),
        'CTR-2025-PAYN-004',
        'Enrutamiento transaccional Bizum, SEPA Instant y transferencias bancarias',
        '2025-06-01',
        '2027-05-31',
        '24x7 99.99% Transaccional - RPO 0 / RTO < 5 min',
        TRUE
    ),
    (
        (SELECT id FROM proveedores WHERE cif_nif = 'A-56789012'),
        'CTR-2025-SCYD-005',
        'Mantenimiento preventivo firewall perimetral y monitorización de eventos',
        '2025-09-01',
        '2026-12-31',
        '24x7 SOC Nivel 1 - SLA 99.9%',
        TRUE
    ),
    (
        (SELECT id FROM proveedores WHERE cif_nif = 'A-67890123'),
        'CTR-2025-DCMS-006',
        'Coubicación física, climatización y doble acometida para bases de datos',
        '2025-01-10',
        '2028-01-09',
        '24x7 Tier IV - Disponibilidad 99.995%',
        TRUE
    )
ON CONFLICT (codigo_referencia) DO UPDATE
SET descripcion = EXCLUDED.descripcion,
    fecha_inicio = EXCLUDED.fecha_inicio,
    fecha_fin = EXCLUDED.fecha_fin,
    nivel_sla = EXCLUDED.nivel_sla,
    activo = EXCLUDED.activo,
    actualizado_en = CURRENT_TIMESTAMP;

-- -----------------------------------------------------------------------------
-- 3. INVENTARIO DE ACTIVOS
-- -----------------------------------------------------------------------------

INSERT INTO activos (nombre, codigo_inventario, tipo_activo, direccion_ip, fqdn, ubicacion, criticidad, responsable_id, proveedor_id, contrato_id, activo)
VALUES
    (
        'API de pagos',
        'ACT-PAY-001',
        'APLICACION_WEB',
        '10.20.30.50',
        'api-pagos.banco-vuln.interno',
        'PRODUCCION / HostingSur Cloud Node-01',
        'CRITICA',
        (SELECT id FROM usuarios WHERE nombre_usuario = 'analyst_sec'),
        (SELECT id FROM proveedores WHERE cif_nif = 'B-98765432'),
        (SELECT id FROM contratos WHERE codigo_referencia = 'CTR-2025-HOST-001'),
        TRUE
    ),
    (
        'Servidor de aplicaciones Core Banking',
        'ACT-SRV-002',
        'SERVIDOR',
        '10.10.10.11',
        'core-app-prod01.banco-vuln.interno',
        'PRODUCCION / Datacenter Madrid Sur Rack A3',
        'CRITICA',
        (SELECT id FROM usuarios WHERE nombre_usuario = 'admin_sec'),
        (SELECT id FROM proveedores WHERE cif_nif = 'B-87654321'),
        (SELECT id FROM contratos WHERE codigo_referencia = 'CTR-2025-CORE-003'),
        TRUE
    ),
    (
        'Base de datos de clientes',
        'ACT-DBD-003',
        'BASE_DATOS',
        '10.10.10.21',
        'pg-clientes-ha.banco-vuln.interno',
        'PRODUCCION / Datacenter Madrid Sur Rack A4',
        'CRITICA',
        (SELECT id FROM usuarios WHERE nombre_usuario = 'admin_sec'),
        (SELECT id FROM proveedores WHERE cif_nif = 'A-67890123'),
        (SELECT id FROM contratos WHERE codigo_referencia = 'CTR-2025-DCMS-006'),
        TRUE
    ),
    (
        'Pasarela Bizum/SEPA',
        'ACT-PAY-004',
        'APLICACION_WEB',
        '10.20.30.55',
        'bizum-gateway.banco-vuln.interno',
        'PRODUCCION / PayNet Private Cloud VPC',
        'CRITICA',
        (SELECT id FROM usuarios WHERE nombre_usuario = 'analyst_sec'),
        (SELECT id FROM proveedores WHERE cif_nif = 'N-45678901'),
        (SELECT id FROM contratos WHERE codigo_referencia = 'CTR-2025-PAYN-004'),
        TRUE
    ),
    (
        'Firewall perimetral',
        'ACT-NET-005',
        'DISPOSITIVO_RED',
        '192.168.1.1',
        'fw-edge-01.banco-vuln.interno',
        'PRODUCCION / Sede Central Madrid DMZ',
        'ALTA',
        (SELECT id FROM usuarios WHERE nombre_usuario = 'analyst_ops'),
        (SELECT id FROM proveedores WHERE cif_nif = 'A-56789012'),
        (SELECT id FROM contratos WHERE codigo_referencia = 'CTR-2025-SCYD-005'),
        TRUE
    ),
    (
        'Portal Web Banca Online',
        'ACT-WEB-006',
        'APLICACION_WEB',
        '10.20.30.40',
        'bancaonline.banco-vuln.interno',
        'PRODUCCION / HostingSur Cloud Node-02',
        'CRITICA',
        (SELECT id FROM usuarios WHERE nombre_usuario = 'analyst_sec'),
        (SELECT id FROM proveedores WHERE cif_nif = 'B-98765432'),
        (SELECT id FROM contratos WHERE codigo_referencia = 'CTR-2025-HOST-001'),
        TRUE
    ),
    (
        'Cluster Kubernetes Preproducción',
        'ACT-CLD-007',
        'SERVICIO_CLOUD',
        '172.16.100.10',
        'k8s-preprod.cloudsecure.interno',
        'PREPRODUCCION / CloudSecure Iberia Pod-EU',
        'MEDIA',
        (SELECT id FROM usuarios WHERE nombre_usuario = 'analyst_ops'),
        (SELECT id FROM proveedores WHERE cif_nif = 'A-12345678'),
        (SELECT id FROM contratos WHERE codigo_referencia = 'CTR-2024-CSEC-002'),
        TRUE
    ),
    (
        'Servidor Directorio Activo LDAP',
        'ACT-SRV-008',
        'SERVIDOR',
        '10.10.10.5',
        'auth-ldap01.banco-vuln.interno',
        'PRODUCCION / Datacenter Madrid Sur Rack B1',
        'ALTA',
        (SELECT id FROM usuarios WHERE nombre_usuario = 'admin_sec'),
        (SELECT id FROM proveedores WHERE cif_nif = 'A-67890123'),
        (SELECT id FROM contratos WHERE codigo_referencia = 'CTR-2025-DCMS-006'),
        TRUE
    ),
    (
        'Switch Troncal Core Datacenter',
        'ACT-NET-009',
        'DISPOSITIVO_RED',
        '10.10.0.1',
        'sw-core-dc01.banco-vuln.interno',
        'PRODUCCION / Datacenter Madrid Sur Rack A1',
        'ALTA',
        (SELECT id FROM usuarios WHERE nombre_usuario = 'admin_sec'),
        (SELECT id FROM proveedores WHERE cif_nif = 'A-56789012'),
        (SELECT id FROM contratos WHERE codigo_referencia = 'CTR-2025-SCYD-005'),
        TRUE
    ),
    (
        'Estación de Operaciones SOC',
        'ACT-WKS-010',
        'ESTACION_TRABAJO',
        '192.168.10.15',
        'ws-soc-analyst01.banco-vuln.interno',
        'PRODUCCION / Sala SOC Madrid Planta 2',
        'BAJA',
        (SELECT id FROM usuarios WHERE nombre_usuario = 'analyst_ops'),
        NULL,
        NULL,
        TRUE
    )
ON CONFLICT (codigo_inventario) DO UPDATE
SET nombre = EXCLUDED.nombre,
    tipo_activo = EXCLUDED.tipo_activo,
    direccion_ip = EXCLUDED.direccion_ip,
    fqdn = EXCLUDED.fqdn,
    ubicacion = EXCLUDED.ubicacion,
    criticidad = EXCLUDED.criticidad,
    responsable_id = EXCLUDED.responsable_id,
    proveedor_id = EXCLUDED.proveedor_id,
    contrato_id = EXCLUDED.contrato_id,
    activo = EXCLUDED.activo,
    actualizado_en = CURRENT_TIMESTAMP;

-- -----------------------------------------------------------------------------
-- 4. CATÁLOGO DE VULNERABILIDADES Y HALLAZGOS
-- -----------------------------------------------------------------------------

INSERT INTO vulnerabilidades (cve_id, titulo, descripcion, vector_cvss, puntuacion_cvss, severidad, publicada_en)
VALUES
    (
        'VFU-0012',
        'Bypass de autenticación y ejecución remota en microservicio de pagos',
        'Fallo crítico en la validación de firmas JWT y sanitización de parámetros REST en el endpoint /api/v1/payments/process que permite ejecución remota de código (RCE).',
        'CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:H/I:H/A:H',
        9.8,
        'CRITICA',
        '2026-01-15'
    ),
    (
        'CVE-2024-3094',
        'Inyección de código malicioso en biblioteca de compresión liblzma / XZ',
        'Puerta trasera maliciosa interceptando funciones SSH y permitiendo omisión de autenticación remota en sistemas Linux basados en paquetes comprometidos.',
        'CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:C/C:H/I:H/A:H',
        10.0,
        'CRITICA',
        '2024-03-29'
    ),
    (
        'CVE-2024-21413',
        'Ejecución remota de código en manejador de hipervínculos de cliente de correo',
        'Omisión de la vista protegida al interpretar esquemas de URI file: con caracteres especiales, permitiendo la fuga de hashes NTLM y ejecución de código.',
        'CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:H/I:H/A:H',
        9.8,
        'CRITICA',
        '2024-02-13'
    ),
    (
        'CVE-2023-38545',
        'Desbordamiento de memoria dinámica (heap) en protocolo SOCKS5 en libcurl',
        'Desbordamiento al resolver nombres de host mayores a 255 bytes cuando la conexión curl delega la resolución al proxy SOCKS5.',
        'CVSS:3.1/AV:N/AC:H/PR:N/UI:N/S:U/C:H/I:H/A:H',
        9.8,
        'CRITICA',
        '2023-10-11'
    ),
    (
        'CVE-2023-44487',
        'Denegación de servicio distribuida por Rapid Reset en protocolo HTTP/2',
        'Saturación de recursos en servidores web y proxies inversos mediante ráfagas continuas de tramas HEADERS seguidas inmediatamente por tramas RST_STREAM.',
        'CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:N/I:N/A:H',
        7.5,
        'ALTA',
        '2023-10-10'
    ),
    (
        'CVE-2024-21626',
        'Fuga de descriptores de archivo en runc que permite escape de contenedor',
        'Descriptores de archivo internos del host sin flag O_CLOEXEC permiten a un contenedor malicioso sobrescribir binarios del nodo anfitrión.',
        'CVSS:3.1/AV:L/AC:L/PR:N/UI:R/S:C/C:H/I:H/A:H',
        8.6,
        'ALTA',
        '2024-01-31'
    ),
    (
        'CVE-2023-38606',
        'Escalada local de privilegios por modificación de registros de memoria del kernel',
        'Fallo de validación en llamadas al sistema que permite a atacantes locales con permisos reducidos modificar memoria del kernel con privilegios de root.',
        'CVSS:3.1/AV:L/AC:L/PR:L/UI:N/S:U/C:H/I:H/A:H',
        7.8,
        'ALTA',
        '2023-07-24'
    ),
    (
        'CVE-2024-22243',
        'Validación inconsistente de URLs en UriComponentsBuilder de Spring',
        'Procesamiento ambiguo de caracteres en la autoridad de la URL que puede derivar en redirecciones abiertas no confiables o ataques SSRF.',
        'CVSS:3.1/AV:N/AC:L/PR:N/UI:R/S:U/C:L/I:L/A:N',
        4.7,
        'MEDIA',
        '2024-02-22'
    ),
    (
        'CVE-2024-27351',
        'Consumo excesivo de ciclos de CPU por Regex catastrófico en Django',
        'Evaluación no lineal de expresiones regulares en validadores de formularios que permite provocar una condición de denegación de servicio sostenida.',
        'CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:N/I:N/A:L',
        5.3,
        'MEDIA',
        '2024-03-04'
    ),
    (
        'CVE-2023-26136',
        'Contaminación de prototipo de objeto en biblioteca tough-cookie',
        'Inyección de propiedades reservadas en objetos JSON al serializar cookies HTTP procedentes de terceros.',
        'CVSS:3.1/AV:N/AC:L/PR:N/UI:R/S:U/C:L/I:L/A:N',
        6.5,
        'MEDIA',
        '2023-07-01'
    ),
    (
        'CVE-2024-0001',
        'Divulgación de cabeceras de versión del servidor web y módulos instalados',
        'Respuestas HTTP con cabeceras Server y X-Powered-By detalladas que facilitan la fase de reconocimiento a potenciales atacantes.',
        'CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:L/I:N/A:N',
        3.7,
        'BAJA',
        '2024-01-05'
    ),
    (
        'CVE-2023-45853',
        'Desbordamiento de entero en descompresión de archivos zip heredados',
        'Requiere interacción voluntaria del usuario abriendo un archivo comprimido especialmente manipulado en utilidades de respaldo secundarias.',
        'CVSS:3.1/AV:L/AC:H/PR:N/UI:R/S:U/C:N/I:N/A:L',
        2.5,
        'BAJA',
        '2023-10-14'
    ),
    (
        'VFU-INFO-001',
        'Verificación de configuración de cifrado en tránsito TLS 1.3 y HSTS',
        'Comprobación rutinaria de cumplimiento de directrices DORA: todos los canales de pago y banca online aplican suites criptográficas robustas.',
        'CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:N/I:N/A:N',
        0.0,
        'INFORMATIVA',
        '2026-01-01'
    )
ON CONFLICT (cve_id) DO UPDATE
SET titulo = EXCLUDED.titulo,
    descripcion = EXCLUDED.descripcion,
    vector_cvss = EXCLUDED.vector_cvss,
    puntuacion_cvss = EXCLUDED.puntuacion_cvss,
    severidad = EXCLUDED.severidad,
    publicada_en = EXCLUDED.publicada_en,
    actualizado_en = CURRENT_TIMESTAMP;

-- Hallazgos vinculados
INSERT INTO hallazgos (activo_id, vulnerabilidad_id, estado, prioridad, detectado_en, asignado_a, fecha_limite)
VALUES
    (
        (SELECT id FROM activos WHERE codigo_inventario = 'ACT-PAY-001'),
        (SELECT id FROM vulnerabilidades WHERE cve_id = 'VFU-0012'),
        'EN_REMEDIACION',
        'URGENTE',
        '2026-10-20 08:30:00+00',
        (SELECT id FROM usuarios WHERE nombre_usuario = 'analyst_sec'),
        '2026-11-15'
    ),
    (
        (SELECT id FROM activos WHERE codigo_inventario = 'ACT-SRV-002'),
        (SELECT id FROM vulnerabilidades WHERE cve_id = 'CVE-2024-21413'),
        'ABIERTO',
        'URGENTE',
        '2026-10-25 11:15:00+00',
        (SELECT id FROM usuarios WHERE nombre_usuario = 'analyst_sec'),
        '2026-11-05'
    ),
    (
        (SELECT id FROM activos WHERE codigo_inventario = 'ACT-WEB-006'),
        (SELECT id FROM vulnerabilidades WHERE cve_id = 'CVE-2023-44487'),
        'EN_REVISION',
        'ALTA',
        '2026-10-22 14:00:00+00',
        (SELECT id FROM usuarios WHERE nombre_usuario = 'analyst_ops'),
        '2026-11-20'
    ),
    (
        (SELECT id FROM activos WHERE codigo_inventario = 'ACT-PAY-004'),
        (SELECT id FROM vulnerabilidades WHERE cve_id = 'CVE-2023-38545'),
        'RESUELTO',
        'URGENTE',
        '2026-10-10 09:00:00+00',
        (SELECT id FROM usuarios WHERE nombre_usuario = 'analyst_sec'),
        '2026-10-20'
    ),
    (
        (SELECT id FROM activos WHERE codigo_inventario = 'ACT-NET-005'),
        (SELECT id FROM vulnerabilidades WHERE cve_id = 'CVE-2024-0001'),
        'RESUELTO',
        'BAJA',
        '2026-10-12 16:45:00+00',
        (SELECT id FROM usuarios WHERE nombre_usuario = 'analyst_ops'),
        '2026-10-15'
    ),
    (
        (SELECT id FROM activos WHERE codigo_inventario = 'ACT-DBD-003'),
        (SELECT id FROM vulnerabilidades WHERE cve_id = 'CVE-2023-38606'),
        'RIESGO_ACEPTADO',
        'MEDIA',
        '2026-09-15 10:00:00+00',
        (SELECT id FROM usuarios WHERE nombre_usuario = 'admin_sec'),
        '2027-01-01'
    ),
    (
        (SELECT id FROM activos WHERE codigo_inventario = 'ACT-CLD-007'),
        (SELECT id FROM vulnerabilidades WHERE cve_id = 'CVE-2024-21626'),
        'FALSO_POSITIVO',
        'BAJA',
        '2026-10-18 12:20:00+00',
        (SELECT id FROM usuarios WHERE nombre_usuario = 'analyst_ops'),
        '2026-12-01'
    ),
    (
        (SELECT id FROM activos WHERE codigo_inventario = 'ACT-PAY-001'),
        (SELECT id FROM vulnerabilidades WHERE cve_id = 'VFU-INFO-001'),
        'RESUELTO',
        'BAJA',
        '2026-10-01 08:00:00+00',
        (SELECT id FROM usuarios WHERE nombre_usuario = 'analyst_sec'),
        '2026-10-01'
    ),
    (
        (SELECT id FROM activos WHERE codigo_inventario = 'ACT-SRV-008'),
        (SELECT id FROM vulnerabilidades WHERE cve_id = 'CVE-2024-22243'),
        'ABIERTO',
        'MEDIA',
        '2026-10-26 17:30:00+00',
        (SELECT id FROM usuarios WHERE nombre_usuario = 'admin_sec'),
        '2026-12-15'
    )
ON CONFLICT (activo_id, vulnerabilidad_id) DO UPDATE
SET estado = EXCLUDED.estado,
    prioridad = EXCLUDED.prioridad,
    asignado_a = EXCLUDED.asignado_a,
    fecha_limite = EXCLUDED.fecha_limite,
    actualizado_en = CURRENT_TIMESTAMP;

-- -----------------------------------------------------------------------------
-- 5. REMEDIACIONES, COMENTARIOS Y EVIDENCIAS
-- -----------------------------------------------------------------------------

INSERT INTO remediaciones (hallazgo_id, plan_accion, fecha_limite, aplicada_en, remediado_por, verificado, verificado_por, verificado_en)
SELECT 
    h.id,
    'Plan de acción urgente para VFU-0012: Actualización del microservicio de pagos a la versión 2.4.1. Incorporación de filtro JwtAuthenticationFilter con validación criptográfica estricta de claims y saneamiento de entradas en endpoints REST. Coordinación con HostingSur S.L. para despliegue de hotfix sin parada de servicio.',
    '2026-11-15',
    NULL,
    (SELECT id FROM usuarios WHERE nombre_usuario = 'analyst_sec'),
    FALSE,
    NULL,
    NULL
FROM hallazgos h
JOIN activos a ON h.activo_id = a.id
JOIN vulnerabilidades v ON h.vulnerabilidad_id = v.id
WHERE a.codigo_inventario = 'ACT-PAY-001' AND v.cve_id = 'VFU-0012'
AND NOT EXISTS (SELECT 1 FROM remediaciones r WHERE r.hallazgo_id = h.id);

INSERT INTO remediaciones (hallazgo_id, plan_accion, fecha_limite, aplicada_en, remediado_por, verificado, verificado_por, verificado_en)
SELECT 
    h.id,
    'Actualización masiva de libcurl a versión 8.4.0 en imágenes Docker de la pasarela de pagos. Desactivación temporal de delegación de proxy SOCKS5.',
    '2026-10-20',
    '2026-10-18 14:30:00+00',
    (SELECT id FROM usuarios WHERE nombre_usuario = 'analyst_sec'),
    TRUE,
    (SELECT id FROM usuarios WHERE nombre_usuario = 'admin_sec'),
    '2026-10-19 10:15:00+00'
FROM hallazgos h
JOIN activos a ON h.activo_id = a.id
JOIN vulnerabilidades v ON h.vulnerabilidad_id = v.id
WHERE a.codigo_inventario = 'ACT-PAY-004' AND v.cve_id = 'CVE-2023-38545'
AND NOT EXISTS (SELECT 1 FROM remediaciones r WHERE r.hallazgo_id = h.id);

INSERT INTO remediaciones (hallazgo_id, plan_accion, fecha_limite, aplicada_en, remediado_por, verificado, verificado_por, verificado_en)
SELECT 
    h.id,
    'Ofuscación de cabeceras de respuesta HTTP (server_tokens off y eliminación de banner de versión en proxy inverso perimetral).',
    '2026-10-15',
    '2026-10-14 09:00:00+00',
    (SELECT id FROM usuarios WHERE nombre_usuario = 'analyst_ops'),
    TRUE,
    (SELECT id FROM usuarios WHERE nombre_usuario = 'analyst_sec'),
    '2026-10-14 16:00:00+00'
FROM hallazgos h
JOIN activos a ON h.activo_id = a.id
JOIN vulnerabilidades v ON h.vulnerabilidad_id = v.id
WHERE a.codigo_inventario = 'ACT-NET-005' AND v.cve_id = 'CVE-2024-0001'
AND NOT EXISTS (SELECT 1 FROM remediaciones r WHERE r.hallazgo_id = h.id);

INSERT INTO comentarios (hallazgo_id, usuario_id, contenido, creado_en)
SELECT 
    h.id,
    (SELECT id FROM usuarios WHERE nombre_usuario = 'analyst_sec'),
    'Detección inicial confirmada mediante escaneo DAST y revisión estática de código. Se genera ticket de incidencia crítica INC-2026-0042 y se notifica al proveedor HostingSur S.L.',
    '2026-10-20 09:00:00+00'
FROM hallazgos h
JOIN activos a ON h.activo_id = a.id
JOIN vulnerabilidades v ON h.vulnerabilidad_id = v.id
WHERE a.codigo_inventario = 'ACT-PAY-001' AND v.cve_id = 'VFU-0012'
AND NOT EXISTS (SELECT 1 FROM comentarios c WHERE c.hallazgo_id = h.id AND c.contenido LIKE 'Detección inicial confirmada%');

INSERT INTO comentarios (hallazgo_id, usuario_id, contenido, creado_en)
SELECT 
    h.id,
    (SELECT id FROM usuarios WHERE nombre_usuario = 'admin_sec'),
    'Reunión técnica mantenida con el responsable de HostingSur S.L. Se comprometen a entregar el parche en entorno de pruebas antes del 05 de noviembre.',
    '2026-10-21 16:30:00+00'
FROM hallazgos h
JOIN activos a ON h.activo_id = a.id
JOIN vulnerabilidades v ON h.vulnerabilidad_id = v.id
WHERE a.codigo_inventario = 'ACT-PAY-001' AND v.cve_id = 'VFU-0012'
AND NOT EXISTS (SELECT 1 FROM comentarios c WHERE c.hallazgo_id = h.id AND c.contenido LIKE 'Reunión técnica mantenida%');

INSERT INTO comentarios (hallazgo_id, usuario_id, contenido, creado_en)
SELECT 
    h.id,
    (SELECT id FROM usuarios WHERE nombre_usuario = 'analyst_sec'),
    'Parche verificado satisfactoriamente en entorno de preproducción. Sin regresiones en transacciones Bizum.',
    '2026-10-19 10:00:00+00'
FROM hallazgos h
JOIN activos a ON h.activo_id = a.id
JOIN vulnerabilidades v ON h.vulnerabilidad_id = v.id
WHERE a.codigo_inventario = 'ACT-PAY-004' AND v.cve_id = 'CVE-2023-38545'
AND NOT EXISTS (SELECT 1 FROM comentarios c WHERE c.hallazgo_id = h.id AND c.contenido LIKE 'Parche verificado satisfactoriamente%');

INSERT INTO evidencias (hallazgo_id, remediacion_id, nombre_fichero, hash_sha256, tipo_mime, ruta_almacenamiento, tamano_bytes, subido_por, subido_en)
SELECT 
    h.id,
    (SELECT r.id FROM remediaciones r WHERE r.hallazgo_id = h.id LIMIT 1),
    'informe_escaneo_vfu0012.pdf',
    'e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855',
    'application/pdf',
    '/var/vulnfollowup/evidencias/2026/10/informe_escaneo_vfu0012.pdf',
    245800,
    (SELECT id FROM usuarios WHERE nombre_usuario = 'analyst_sec'),
    '2026-10-20 09:30:00+00'
FROM hallazgos h
JOIN activos a ON h.activo_id = a.id
JOIN vulnerabilidades v ON h.vulnerabilidad_id = v.id
WHERE a.codigo_inventario = 'ACT-PAY-001' AND v.cve_id = 'VFU-0012'
AND NOT EXISTS (SELECT 1 FROM evidencias e WHERE e.nombre_fichero = 'informe_escaneo_vfu0012.pdf');

INSERT INTO evidencias (hallazgo_id, remediacion_id, nombre_fichero, hash_sha256, tipo_mime, ruta_almacenamiento, tamano_bytes, subido_por, subido_en)
SELECT 
    h.id,
    (SELECT r.id FROM remediaciones r WHERE r.hallazgo_id = h.id LIMIT 1),
    'comprobacion_curl_libcurl840.txt',
    '3f79bb7b435b05321651daefd374cdc681dc06faa65e374e38337b88ca046dea',
    'text/plain',
    '/var/vulnfollowup/evidencias/2026/10/comprobacion_curl_libcurl840.txt',
    1024,
    (SELECT id FROM usuarios WHERE nombre_usuario = 'analyst_sec'),
    '2026-10-18 15:00:00+00'
FROM hallazgos h
JOIN activos a ON h.activo_id = a.id
JOIN vulnerabilidades v ON h.vulnerabilidad_id = v.id
WHERE a.codigo_inventario = 'ACT-PAY-004' AND v.cve_id = 'CVE-2023-38545'
AND NOT EXISTS (SELECT 1 FROM evidencias e WHERE e.nombre_fichero = 'comprobacion_curl_libcurl840.txt');

-- -----------------------------------------------------------------------------
-- 6. REGISTRO DE IMPORTACIONES POR LOTE
-- -----------------------------------------------------------------------------

INSERT INTO importaciones_lote (nombre_fichero, total_registros, registros_exito, registros_error, estado, detalles_error, ejecutado_por, iniciado_en, finalizado_en)
SELECT 
    'data/vulnerabilities_valid.json',
    22,
    22,
    0,
    'COMPLETADO',
    NULL,
    (SELECT id FROM usuarios WHERE nombre_usuario = 'admin_sec'),
    '2026-10-27 10:00:00+00',
    '2026-10-27 10:00:04+00'
WHERE NOT EXISTS (SELECT 1 FROM importaciones_lote WHERE nombre_fichero = 'data/vulnerabilities_valid.json');

INSERT INTO importaciones_lote (nombre_fichero, total_registros, registros_exito, registros_error, estado, detalles_error, ejecutado_por, iniciado_en, finalizado_en)
SELECT 
    'data/vulnerabilities_invalid_rollback.json',
    8,
    0,
    8,
    'FALLIDO',
    'Transacción revertida (Rollback). Error de validación en registro #5: Severidad incompatible con puntuación CVSS 9.8 (violación de regla de negocio). 0 registros persistidos.',
    (SELECT id FROM usuarios WHERE nombre_usuario = 'analyst_sec'),
    '2026-10-27 11:30:00+00',
    '2026-10-27 11:30:01+00'
WHERE NOT EXISTS (SELECT 1 FROM importaciones_lote WHERE nombre_fichero = 'data/vulnerabilities_invalid_rollback.json');

COMMIT;
