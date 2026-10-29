-- =============================================================================
-- Semilla S003: Catálogo de Vulnerabilidades, CVSS y Hallazgos (Relación N:M)
-- =============================================================================
-- Requisitos del enunciado:
-- 1. Cobertura de todas las severidades: INFORMATIVA (0.0), BAJA (0.1-3.9),
--    MEDIA (4.0-6.9), ALTA (7.0-8.9) y CRITICA (9.0-10.0).
-- 2. Vulnerabilidad obligatoria del enunciado:
--    VFU-0012 (CVSS 9.8, Crítica, vector CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:H/I:H/A:H)
--    asociada al activo "API de pagos" de HostingSur S.L. en estado EN_REMEDIACION
--    (Pendiente de Remediación).
-- 3. Cobertura de todos los estados del ciclo de remediación:
--    ABIERTO, EN_REVISION, EN_REMEDIACION, RESUELTO, FALSO_POSITIVO, RIESGO_ACEPTADO.
-- 4. Idempotencia mediante ON CONFLICT DO UPDATE.
-- =============================================================================

-- 1. Catálogo de Vulnerabilidades con puntuaciones y vectores CVSS coherentes
INSERT INTO vulnerabilidades (cve_id, titulo, descripcion, vector_cvss, puntuacion_cvss, severidad, publicada_en)
VALUES
    -- Vulnerabilidad obligatoria del enunciado
    (
        'VFU-0012',
        'Bypass de autenticación y ejecución remota en microservicio de pagos',
        'Fallo crítico en la validación de firmas JWT y sanitización de parámetros REST en el endpoint /api/v1/payments/process que permite ejecución remota de código (RCE).',
        'CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:H/I:H/A:H',
        9.8,
        'CRITICA',
        '2026-01-15'
    ),
    -- CVE-2024-3094 (Puerta trasera XZ Utils)
    (
        'CVE-2024-3094',
        'Inyección de código malicioso en biblioteca de compresión liblzma / XZ',
        'Puerta trasera maliciosa interceptando funciones SSH y permitiendo omisión de autenticación remota en sistemas Linux basados en paquetes comprometidos.',
        'CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:C/C:H/I:H/A:H',
        10.0,
        'CRITICA',
        '2024-03-29'
    ),
    -- CVE-2024-21413 (Microsoft Outlook RCE MonikerLink)
    (
        'CVE-2024-21413',
        'Ejecución remota de código en manejador de hipervínculos de cliente de correo',
        'Omisión de la vista protegida al interpretar esquemas de URI file: con caracteres especiales, permitiendo la fuga de hashes NTLM y ejecución de código.',
        'CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:H/I:H/A:H',
        9.8,
        'CRITICA',
        '2024-02-13'
    ),
    -- CVE-2023-38545 (libcurl SOCKS5 Heap Overflow)
    (
        'CVE-2023-38545',
        'Desbordamiento de memoria dinámica (heap) en protocolo SOCKS5 en libcurl',
        'Desbordamiento al resolver nombres de host mayores a 255 bytes cuando la conexión curl delega la resolución al proxy SOCKS5.',
        'CVSS:3.1/AV:N/AC:H/PR:N/UI:N/S:U/C:H/I:H/A:H',
        9.8,
        'CRITICA',
        '2023-10-11'
    ),
    -- CVE-2023-44487 (HTTP/2 Rapid Reset Attack)
    (
        'CVE-2023-44487',
        'Denegación de servicio distribuida por Rapid Reset en protocolo HTTP/2',
        'Saturación de recursos en servidores web y proxies inversos mediante ráfagas continuas de tramas HEADERS seguidas inmediatamente por tramas RST_STREAM.',
        'CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:N/I:N/A:H',
        7.5,
        'ALTA',
        '2023-10-10'
    ),
    -- CVE-2024-21626 (runc Leaky Vessels Container Escape)
    (
        'CVE-2024-21626',
        'Fuga de descriptores de archivo en runc que permite escape de contenedor',
        'Descriptores de archivo internos del host sin flag O_CLOEXEC permiten a un contenedor malicioso sobrescribir binarios del nodo anfitrión.',
        'CVSS:3.1/AV:L/AC:L/PR:N/UI:R/S:C/C:H/I:H/A:H',
        8.6,
        'ALTA',
        '2024-01-31'
    ),
    -- CVE-2023-38606 (Kernel Memory Corruption)
    (
        'CVE-2023-38606',
        'Escalada local de privilegios por modificación de registros de memoria del kernel',
        'Fallo de validación en llamadas al sistema que permite a atacantes locales con permisos reducidos modificar memoria del kernel con privilegios de root.',
        'CVSS:3.1/AV:L/AC:L/PR:L/UI:N/S:U/C:H/I:H/A:H',
        7.8,
        'ALTA',
        '2023-07-24'
    ),
    -- CVE-2024-22243 (Spring Framework UriComponentsBuilder Open Redirect)
    (
        'CVE-2024-22243',
        'Validación inconsistente de URLs en UriComponentsBuilder de Spring',
        'Procesamiento ambiguo de caracteres en la autoridad de la URL que puede derivar en redirecciones abiertas no confiables o ataques SSRF.',
        'CVSS:3.1/AV:N/AC:L/PR:N/UI:R/S:U/C:L/I:L/A:N',
        4.7,
        'MEDIA',
        '2024-02-22'
    ),
    -- CVE-2024-27351 (Django Regular Expression DoS)
    (
        'CVE-2024-27351',
        'Consumo excesivo de ciclos de CPU por Regex catastrófico en Django',
        'Evaluación no lineal de expresiones regulares en validadores de formularios que permite provocar una condición de denegación de servicio sostenida.',
        'CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:N/I:N/A:L',
        5.3,
        'MEDIA',
        '2024-03-04'
    ),
    -- CVE-2023-26136 (Node.js tough-cookie Prototype Pollution)
    (
        'CVE-2023-26136',
        'Contaminación de prototipo de objeto en biblioteca tough-cookie',
        'Inyección de propiedades reservadas en objetos JSON al serializar cookies HTTP procedentes de terceros.',
        'CVSS:3.1/AV:N/AC:L/PR:N/UI:R/S:U/C:L/I:L/A:N',
        6.5,
        'MEDIA',
        '2023-07-01'
    ),
    -- CVE-2024-0001 (Banner Grabbing & Server Version Disclosure)
    (
        'CVE-2024-0001',
        'Divulgación de cabeceras de versión del servidor web y módulos instalados',
        'Respuestas HTTP con cabeceras Server y X-Powered-By detalladas que facilitan la fase de reconocimiento a potenciales atacantes.',
        'CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:L/I:N/A:N',
        3.7,
        'BAJA',
        '2024-01-05'
    ),
    -- CVE-2023-45853 (MiniZip Integer Overflow)
    (
        'CVE-2023-45853',
        'Desbordamiento de entero en descompresión de archivos zip heredados',
        'Requiere interacción voluntaria del usuario abriendo un archivo comprimido especialmente manipulado en utilidades de respaldo secundarias.',
        'CVSS:3.1/AV:L/AC:H/PR:N/UI:R/S:U/C:N/I:N/A:L',
        2.5,
        'BAJA',
        '2023-10-14'
    ),
    -- VFU-INFO-001 (Auditoría DORA TLS 1.3 Informativa)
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

-- 2. Hallazgos (Instancias detectadas: Relación N:M Activo <-> Vulnerabilidad)
INSERT INTO hallazgos (activo_id, vulnerabilidad_id, estado, prioridad, detectado_en, asignado_a, fecha_limite)
VALUES
    -- 1. Hallazgo del enunciado: VFU-0012 en "API de pagos" (HostingSur S.L.) -> EN_REMEDIACION
    (
        (SELECT id FROM activos WHERE codigo_inventario = 'ACT-PAY-001'),
        (SELECT id FROM vulnerabilidades WHERE cve_id = 'VFU-0012'),
        'EN_REMEDIACION',
        'URGENTE',
        '2026-10-20 08:30:00+00',
        (SELECT id FROM usuarios WHERE nombre_usuario = 'analyst_sec'),
        '2026-11-15'
    ),
    -- 2. Hallazgo ABIERTO en Core Banking
    (
        (SELECT id FROM activos WHERE codigo_inventario = 'ACT-SRV-002'),
        (SELECT id FROM vulnerabilidades WHERE cve_id = 'CVE-2024-21413'),
        'ABIERTO',
        'URGENTE',
        '2026-10-25 11:15:00+00',
        (SELECT id FROM usuarios WHERE nombre_usuario = 'analyst_sec'),
        '2026-11-05'
    ),
    -- 3. Hallazgo EN_REVISION en Portal Web Banca Online
    (
        (SELECT id FROM activos WHERE codigo_inventario = 'ACT-WEB-006'),
        (SELECT id FROM vulnerabilidades WHERE cve_id = 'CVE-2023-44487'),
        'EN_REVISION',
        'ALTA',
        '2026-10-22 14:00:00+00',
        (SELECT id FROM usuarios WHERE nombre_usuario = 'analyst_ops'),
        '2026-11-20'
    ),
    -- 4. Hallazgo RESUELTO en Pasarela Bizum/SEPA
    (
        (SELECT id FROM activos WHERE codigo_inventario = 'ACT-PAY-004'),
        (SELECT id FROM vulnerabilidades WHERE cve_id = 'CVE-2023-38545'),
        'RESUELTO',
        'URGENTE',
        '2026-10-10 09:00:00+00',
        (SELECT id FROM usuarios WHERE nombre_usuario = 'analyst_sec'),
        '2026-10-20'
    ),
    -- 5. Hallazgo RESUELTO en Firewall perimetral
    (
        (SELECT id FROM activos WHERE codigo_inventario = 'ACT-NET-005'),
        (SELECT id FROM vulnerabilidades WHERE cve_id = 'CVE-2024-0001'),
        'RESUELTO',
        'BAJA',
        '2026-10-12 16:45:00+00',
        (SELECT id FROM usuarios WHERE nombre_usuario = 'analyst_ops'),
        '2026-10-15'
    ),
    -- 6. Hallazgo RIESGO_ACEPTADO en Base de datos de clientes
    (
        (SELECT id FROM activos WHERE codigo_inventario = 'ACT-DBD-003'),
        (SELECT id FROM vulnerabilidades WHERE cve_id = 'CVE-2023-38606'),
        'RIESGO_ACEPTADO',
        'MEDIA',
        '2026-09-15 10:00:00+00',
        (SELECT id FROM usuarios WHERE nombre_usuario = 'admin_sec'),
        '2027-01-01'
    ),
    -- 7. Hallazgo FALSO_POSITIVO en Cluster Kubernetes Preproducción
    (
        (SELECT id FROM activos WHERE codigo_inventario = 'ACT-CLD-007'),
        (SELECT id FROM vulnerabilidades WHERE cve_id = 'CVE-2024-21626'),
        'FALSO_POSITIVO',
        'BAJA',
        '2026-10-18 12:20:00+00',
        (SELECT id FROM usuarios WHERE nombre_usuario = 'analyst_ops'),
        '2026-12-01'
    ),
    -- 8. Hallazgo Informativo RESUELTO en API de pagos
    (
        (SELECT id FROM activos WHERE codigo_inventario = 'ACT-PAY-001'),
        (SELECT id FROM vulnerabilidades WHERE cve_id = 'VFU-INFO-001'),
        'RESUELTO',
        'BAJA',
        '2026-10-01 08:00:00+00',
        (SELECT id FROM usuarios WHERE nombre_usuario = 'analyst_sec'),
        '2026-10-01'
    ),
    -- 9. Hallazgo ABIERTO en Servidor LDAP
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
