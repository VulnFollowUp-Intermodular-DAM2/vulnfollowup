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
