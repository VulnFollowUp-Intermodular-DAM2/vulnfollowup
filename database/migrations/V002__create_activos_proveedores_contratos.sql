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
