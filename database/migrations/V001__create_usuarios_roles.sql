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
