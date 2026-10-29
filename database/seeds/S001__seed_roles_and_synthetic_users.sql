-- =============================================================================
-- Semilla S001: Catálogo de Roles y Cuentas de Usuario Sintéticas
-- =============================================================================
-- Módulo: Usuarios, Roles y Control de Acceso (CU1 / RBAC)
-- Requisitos de seguridad:
-- 1. Contraseñas NO almacenadas en texto plano (Hashes BCrypt con coste 12).
-- 2. Cobertura de los 3 perfiles obligatorios: ADMIN, ANALYST y VIEWER.
-- 3. Idempotencia: ON CONFLICT DO UPDATE / DO NOTHING para permitir reejecución limpia.
--
-- Credenciales de prueba para desarrollo local y defensa:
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

-- 1. Asegurar catálogo de roles maestros
INSERT INTO roles (nombre, descripcion)
VALUES 
    ('ADMIN', 'Administrador con acceso total, gestión de usuarios, proveedores y configuración'),
    ('ANALYST', 'Analista de seguridad para gestión de activos, vulnerabilidades, hallazgos y remediación'),
    ('VIEWER', 'Perfil de consulta, auditoría y visualización de informes (solo lectura)')
ON CONFLICT (nombre) DO UPDATE
SET descripcion = EXCLUDED.descripcion;

-- 2. Inserción de usuarios sintéticos con hash seguro BCrypt (coste 12)
INSERT INTO usuarios (nombre_usuario, email, password_hash, activo)
VALUES
    -- Administrador de Seguridad (Admin#Vuln2026!)
    ('admin_sec', 'admin@vulnfollowup.local', '$2b$12$nNERLuacT2OE2lj3JRRjwedRxPxlGo49FNcNLtb37s7XRO5C86nHi', TRUE),
    -- Analista de Ciberseguridad Principal (Analyst#Vuln2026!)
    ('analyst_sec', 'analyst@vulnfollowup.local', '$2b$12$kOReptRMxWH4NKyRx8NnVePf74aP8XfT.JcTVWaihe7p8OqKLp.ga', TRUE),
    -- Auditor / Observador de Cumplimiento DORA (Viewer#Vuln2026!)
    ('viewer_sec', 'viewer@vulnfollowup.local', '$2b$12$tI/0OSQE8L66uP.7ciX1NeZvcGYRJsRU6F.efmbKykdMG.w97f3ge', TRUE),
    -- Analista de Operaciones SOC (Analyst#Ops2026!)
    ('analyst_ops', 'analyst.ops@vulnfollowup.local', '$2b$12$n8rvy6MsERer8Gqk7X8Y1O2296ACaSPbdX8TAD2vqT2rm8E3H4TGm', TRUE),
    -- Administrador Secundario / Contingencia (Admin#Backup2026!)
    ('admin_backup', 'backup.admin@vulnfollowup.local', '$2b$12$OT41yLWIiYehMXf.JtG.CeB5wuwRL5XKwk8ZlzIW03ANj2vn0G7vy', TRUE)
ON CONFLICT (nombre_usuario) DO UPDATE
SET email = EXCLUDED.email,
    password_hash = EXCLUDED.password_hash,
    activo = EXCLUDED.activo,
    actualizado_en = CURRENT_TIMESTAMP;

-- 3. Asignación de Roles en usuario_rol (Relación N:M)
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
