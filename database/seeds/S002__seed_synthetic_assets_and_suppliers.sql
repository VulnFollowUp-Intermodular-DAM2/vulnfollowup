-- =============================================================================
-- Semilla S002: Proveedores TIC (Módulo SGE / DORA), Contratos y Activos
-- =============================================================================
-- Requisitos del enunciado:
-- 1. Al menos 5 proveedores TIC realistas del sector financiero.
-- 2. Caso de ejemplo obligatorio: "HostingSur S.L." (Criticidad: ALTA, contrato
--    vinculado a "API de pagos", fecha de revisión anual en marzo).
-- 3. Caso DORA obligatorio: Proveedor "en riesgo" con fecha de revisión vencida
--    ("CloudSecure Iberia S.A.", fecha fin: 2026-02-28, estado en riesgo).
-- 4. Al menos 8 activos tecnológicos variados vinculados a sus proveedores,
--    contratos, responsables y entornos.
-- 5. Idempotencia mediante ON CONFLICT DO UPDATE.
-- =============================================================================

-- 1. Proveedores TIC (Sistemas de Gestión Empresarial - SGE / Reglamento DORA)
INSERT INTO proveedores (nombre, cif_nif, email_contacto, telefono_contacto, criticidad, activo)
VALUES
    -- Proveedor del enunciado (Hosting Cloud para API de pagos)
    ('HostingSur S.L.', 'B-98765432', 'contacto@hostingsur.ejemplo.es', '+34 954 112 233', 'ALTA', TRUE),
    -- Proveedor en riesgo DORA (Auditoría y revisión contractual vencida)
    ('CloudSecure Iberia S.A.', 'A-12345678', 'soporte@cloudsecure-iberia.ejemplo.es', '+34 912 345 678', 'ALTA', TRUE),
    -- Proveedor misión crítica Core Banking
    ('CoreBanking Solutions España S.L.', 'B-87654321', 'core@corebanking-solutions.ejemplo.es', '+34 933 456 789', 'CRITICA', TRUE),
    -- Proveedor pasarela de pagos interbancarios
    ('PayNet Gateway Services B.V.', 'N-45678901', 'compliance@paynet-gateway.ejemplo.nl', '+31 20 123 4567', 'CRITICA', TRUE),
    -- Proveedor de ciberseguridad gestionada y perímetro
    ('Securitas Cyber Defense S.A.', 'A-56789012', 'soc@securitas-cyber.ejemplo.es', '+34 911 223 344', 'MEDIA', TRUE),
    -- Proveedor de infraestructura física y datacenter
    ('Datacenter Madrid Sur S.A.', 'A-67890123', 'infra@datacentermadrid.ejemplo.es', '+34 910 887 766', 'BAJA', TRUE)
ON CONFLICT (cif_nif) DO UPDATE
SET nombre = EXCLUDED.nombre,
    email_contacto = EXCLUDED.email_contacto,
    telefono_contacto = EXCLUDED.telefono_contacto,
    criticidad = EXCLUDED.criticidad,
    activo = EXCLUDED.activo,
    actualizado_en = CURRENT_TIMESTAMP;

-- 2. Contratos y Acuerdos de Nivel de Servicio (SLA / DORA)
INSERT INTO contratos (proveedor_id, codigo_referencia, descripcion, fecha_inicio, fecha_fin, nivel_sla, activo)
VALUES
    -- Contrato HostingSur S.L. (Revisión DORA anual: Marzo 2027)
    (
        (SELECT id FROM proveedores WHERE cif_nif = 'B-98765432'),
        'CTR-2025-HOST-001',
        'Alojamiento Cloud API de pagos - Revisión DORA programada para marzo',
        '2025-03-01',
        '2027-03-31',
        '24x7 99.95% - Alta Disponibilidad Tier III',
        TRUE
    ),
    -- Contrato CloudSecure Iberia S.A. (VENCIDO / EN RIESGO DORA para pruebas de regla de negocio)
    (
        (SELECT id FROM proveedores WHERE cif_nif = 'A-12345678'),
        'CTR-2024-CSEC-002',
        'Servicios cloud preproducción - ALERTA DORA: Revisión y contrato vencidos (Proveedor en riesgo)',
        '2024-01-15',
        '2026-02-28',
        '8x5 Soporte Básico (Caducado)',
        TRUE
    ),
    -- Contrato CoreBanking Solutions España S.L.
    (
        (SELECT id FROM proveedores WHERE cif_nif = 'B-87654321'),
        'CTR-2025-CORE-003',
        'Soporte L3 y mantenimiento del motor transaccional bancario',
        '2025-01-01',
        '2027-12-31',
        '24x7 99.99% Misión Crítica - Respuesta < 15 min',
        TRUE
    ),
    -- Contrato PayNet Gateway Services B.V.
    (
        (SELECT id FROM proveedores WHERE cif_nif = 'N-45678901'),
        'CTR-2025-PAYN-004',
        'Enrutamiento transaccional Bizum, SEPA Instant y transferencias bancarias',
        '2025-06-01',
        '2027-05-31',
        '24x7 99.99% Transaccional - RPO 0 / RTO < 5 min',
        TRUE
    ),
    -- Contrato Securitas Cyber Defense S.A.
    (
        (SELECT id FROM proveedores WHERE cif_nif = 'A-56789012'),
        'CTR-2025-SCYD-005',
        'Mantenimiento preventivo firewall perimetral y monitorización de eventos',
        '2025-09-01',
        '2026-12-31',
        '24x7 SOC Nivel 1 - SLA 99.9%',
        TRUE
    ),
    -- Contrato Datacenter Madrid Sur S.A.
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

-- 3. Inventario de Activos Tecnológicos a Proteger
INSERT INTO activos (nombre, codigo_inventario, tipo_activo, direccion_ip, fqdn, ubicacion, criticidad, responsable_id, proveedor_id, contrato_id, activo)
VALUES
    -- 1. Activo obligatorio del enunciado vinculado a HostingSur S.L.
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
    -- 2. Servidor de aplicaciones Core Banking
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
    -- 3. Base de datos de clientes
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
    -- 4. Pasarela Bizum/SEPA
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
    -- 5. Firewall perimetral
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
    -- 6. Portal Web Banca Online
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
    -- 7. Cluster Kubernetes Preproducción (Vinculado a proveedor en riesgo DORA)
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
    -- 8. Servidor Directorio Activo LDAP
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
    -- 9. Switch Troncal Core Datacenter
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
    -- 10. Estación de Operaciones SOC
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
