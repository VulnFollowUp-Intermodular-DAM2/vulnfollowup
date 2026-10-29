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
