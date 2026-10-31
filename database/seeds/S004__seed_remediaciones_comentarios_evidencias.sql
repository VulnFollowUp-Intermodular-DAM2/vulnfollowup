-- =============================================================================
-- Semilla S004: Remediaciones, Comentarios, Evidencias e Importaciones por Lote
-- =============================================================================
-- Requisitos del enunciado:
-- 1. Planes de remediación para hallazgos críticos (incluyendo VFU-0012 en API
--    de pagos y hallazgos resueltos con verificación cruzada).
-- 2. Trazabilidad con comentarios técnicos de analistas y administradores.
-- 3. Evidencias con metadatos y hashes SHA-256 criptográficos reales (64 hex).
-- 4. Registro histórico de importación por lotes en importaciones_lote.
-- 5. Idempotencia y coherencia referencial.
-- =============================================================================

-- 1. Planes de Remediación
-- Limpiar remediaciones previas asociadas a los hallazgos antes de reinsertar si se ejecuta en modo idempotente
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

-- Remediación aplicada y verificada para CVE-2023-38545 en Pasarela Bizum/SEPA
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

-- Remediación aplicada y verificada para CVE-2024-0001 en Firewall Perimetral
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

-- 2. Historial de Comentarios Técnicos en Hallazgos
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

-- 3. Evidencias Adjuntas con Hashes Criptográficos SHA-256 (64 caracteres hexadecimales)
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

-- 4. Registro Histórico de Importaciones de Lotes JSON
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
