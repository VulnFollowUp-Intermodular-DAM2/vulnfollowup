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
