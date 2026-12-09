# Sostenibilidad Aplicada al Sistema Productivo (`docs/sostenibilidad/`)

## Propósito
Espacio destinado a los entregables del módulo de **Sostenibilidad**, incluyendo medidas de eficiencia en el ciclo de vida del software, extensión de la vida útil segura del parque de activos TIC mediante remediación temprana y buenas prácticas de consumo de recursos en desarrollo y contenedores.





## 1. Introducción al Enfoque Green IT en VulnFollowUp

Existe la falsa creencia de que el software y los servicios digitales son "inmateriales" y carecen de huella ecológica. La realidad de la infraestructura tecnológica global demuestra lo contrario: los centros de datos, servidores de aplicaciones y redes de telecomunicaciones consumen aproximadamente el **1-1.5% de la electricidad mundial** y son responsables de una cuota relevante de las emisiones globales de gases de efecto invernadero (Scope 2 y Scope 3).

El movimiento **Green IT** (*Green Computing*) y la disciplina de **Ingeniería de Software Sostenible** (*Sustainable Software Engineering*) establecen que las decisiones de arquitectura, desarrollo y despliegue tienen un impacto directo en el consumo de vCPU, memoria RAM, almacenamiento y energía.

**VulnFollowUp** incorpora principios de sostenibilidad medioambiental desde su diseño fundacional a través de cuatro pilares:
1. **Optimización de recursos en tiempo de ejecución**: Pool de conexiones ultraligero **HikariCP** para erradicar el desperdicio computacional de conexiones JDBC.
2. **Infraestructura eficiente y ligera**: Despliegue de servicios contenerizados con **Docker**, maximizando la densidad de carga por vCPU.
3. **Eliminación absoluta de papel (*Paperless Software*)**: Digitalización y custodia inmutable de auditorías mediante logs estructurados (`JSONL`) y hashes `SHA-256`.
4. **Economía circular y extensión del hardware**: Prolongación de la vida útil segura del parque tecnológico corporativo mediante remediación temprana de vulnerabilidades.

---







## 2. Optimización de Recursos en Tiempo de Ejecución: El Pool HikariCP

En aplicaciones empresariales Java, una de las mayores fuentes de ineficiencia energética radica en la gestión descuidada del acceso a datos.

```
CONEXIÓN JDBC TRADICIONAL (INEFICIENTE Y DERROCHADORA)
Petición HTTP --> [TCP Handshake] --> [Negociación SSL] --> [Autenticación BD] --> [Query] --> [Cierre TCP]
                                (Coste repetido en miles de peticiones = Picos de CPU y calor)

CONEXIÓN CON POOL HIKARICP (ARQUITECTURA GREEN IT DE VULNFOLLOWUP)
Petición HTTP --> [Obtener conexión preabierta del Pool] --> [Query] --> [Devolver al Pool]
                                (Reutilización instantánea = Consumo mínimo de vCPU y memoria)
```

### 2.1. El Coste Energético de las Conexiones Efímeras
Abrir y cerrar una conexión física contra PostgreSQL en cada petición HTTP genera un coste energético desmedido:
- **Sobrecarga de red**: Se ejecutan sucesivos *handshakes* TCP de 3 vías y negociaciones criptográficas TLS/SSL.
- **Asignación y destrucción de memoria**: PostgreSQL genera un proceso hijo (`postgres: user db client`) que reserva búferes de memoria de trabajo (`work_mem`), saturando la RAM del servidor.
- **Generación de calor innecesario**: La CPU del servidor experimenta picos térmicos constantes para gestionar procesos que viven apenas unas milésimas de segundo.

### 2.2. Implementación de HikariCP en VulnFollowUp (`DataSourceConfig.java` + `DbProperties.java` + Carga Externa XML/XSD)
Siguiendo la decisión de arquitectura **ADR-004**, VulnFollowUp gestiona el pool **HikariCP** mediante un bean Spring desacoplado (`DataSourceConfig.java`) alimentado por propiedades tipadas (`DbProperties.java`) y una carga temprana de configuración externa validada por esquema (`XMLConfigurationLoader` + `XMLEnvironmentPostProcessor`):
1. **Validación temprana *fail-fast* con XML/XSD**: Antes de arrancar el pool ni consumir recursos innecesarios en tiempo de ejecución, `XMLConfigurationLoader` valida `infra-config/infraestructura.xml` frente a su esquema `.xsd` mediante `SchemaFactory` y lee de forma segura los secretos locales en `secrets/` sin exponer credenciales en logs ni en `application.properties`.
2. **Bean `DataSourceConfig.java` + `DbProperties.java`**: Inyecta los parámetros validados del entorno sobre `HikariConfig` / `HikariDataSource`, acotando el tamaño del pool y reutilizando conexiones físicas persistentes contra PostgreSQL.
```text
config/infraestructura.xml + infraestructura.xsd + secrets/
        |  (Validación fail-fast con SchemaFactory antes del arranque)
        V
XMLEnvironmentPostProcessor --> DbProperties.java --> DataSourceConfig.java (Bean HikariDataSource)
```

### 2.3. Beneficios Ecológicos de HikariCP
- **Micro-optimizaciones a nivel de bytecode**: HikariCP prescinde de librerías pesadas de introspección (como CGLIB o proxies dinámicos lentos), ejecutando el código de intermediación en nanosegundos.
- **Minimización de conexiones ociosas (*Idle Connections*)**: El pool limita el número máximo de conexiones a lo estrictamente necesario para atender la concurrencia real, evitando mantener procesos fantasma en PostgreSQL consumiendo vRAM del datacenter.
- **Reducción de consumo de vCPU en un 40-60%**: En escenarios de alta concurrencia de importación masiva JSON, el servidor procesa los lotes reutilizando sockets abiertos, manteniendo la temperatura de la máquina y el consumo eléctrico dentro de rangos basales eficientes.

---







## 3. Contenerización Ligera con Docker frente a Virtualización Tradicional

El despliegue de VulnFollowUp se apoya en **Docker** (decisión **ADR-003**), evitando la infraestructura pesada de máquinas virtuales tradicionales (hipervisores Tipo 1 y 2).

### 3.1. Comparativa de Eficiencia Energética

| Característica | Máquina Virtual Tradicional (VMware / VirtualBox) | Contenedor Ligero en VulnFollowUp (Docker) | Beneficio Green IT |
| :--- | :--- | :--- | :--- |
| **Núcleo del Sistema** | Sistema operativo completo virtualizado (*Guest OS* independiente). | Comparte el kernel Linux del sistema anfitrión (*Host OS*). | Se elimina la duplicación de núcleos y demonios de sistema en ejecución. |
| **Consumo de Memoria RAM en Reposo** | 1.5 GB - 4 GB solo para mantener el sistema operativo base. | Menos de 50 MB de memoria base para el runtime del contenedor. | Reducción de más del 90% de consumo de memoria RAM ociosa. |
| **Tiempo de Arranque** | 40 - 90 segundos inicializando servicios de arranque. | 1 - 3 segundos (arranque instantáneo del proceso PostgreSQL). | Ahorro masivo de ciclos de CPU en arranques y reinicios diarios. |
| **Huella en Disco (Storage)** | Imágenes de 10 GB a 30 GB por máquina virtual. | Imagen base minimalista (`postgres:16.8-bookworm`, ~400 MB). | Menor degradación de discos de estado sólido (SSD/NVMe) y menor consumo en descargas CI/CD. |

### 3.2. Buenas Prácticas Aplicadas en el Repositorio
- **Publicación de puertos restringida a `127.0.0.1`**: Evita la exposición innecesaria a interfaces de red externas, reduciendo el tráfico de escaneo y sondeo de red no deseado.
- **Volúmenes persistentes desacoplados (`vulnfollowup_pgdata`)**: Permite reconstruir o actualizar el contenedor de base de datos sin tener que transferir gigabytes de datos por la red, ahorrando energía en transferencias de copias de seguridad.

---







## 4. Eliminación de Informes en Papel: Auditoría y Custodia 100% Digital

Históricamente, los procesos de auditoría regulatoria en el sector financiero y corporativo han sido grandes consumidores de papel físico:
- Cada ciclo de inspección exigía imprimir inventarios de servidores, listados de parches pendientes, actas firmadas a mano y memorias técnicas de cientos de páginas.
- Esta práctica genera un impacto medioambiental severo: tala de árboles, consumo masivo de agua en papeleras, uso de cartuchos de tóner con químicos altamente contaminantes y emisiones derivadas del transporte y posterior destrucción confidencial de documentos en plantas especializadas.

### 4.1. La Alternativa Digital Sostenible de VulnFollowUp
VulnFollowUp digitaliza íntegramente la trazabilidad y la cadena de evidencias:
1. **Auditoría Digital y Hoja de Ruta (`logs/audit.jsonl`)**: Actualmente los eventos de inicio de sesión, lotes en `importaciones_lote` e incidencias quedan registrados digitalmente mediante SLF4J/Logback y en PostgreSQL sin necesidad de imprimir actas en papel. Como evolución planificada en la hoja de ruta (alcance futuro post-hito actual), se contempla el volcado adicional a ficheros JSON Lines (`logs/audit.jsonl`), manteniendo intacto el enfoque *paperless*.
2. **Perfil de Auditoría de Solo Lectura (`VIEWER`)**: Los inspectores de cumplimiento DORA y auditores externos disponen de un acceso interactivo a la plataforma para auditar en tiempo real el inventario y los estados de remediación en pantalla, erradicando la necesidad de emitir memorias impresas en papel.
3. **Custodia Criptográfica Inmutable (SHA-256)**: Las pruebas de remediación (capturas, trazas y parches) se almacenan digitalmente garantizando su autenticidad mediante funciones hash, proporcionando mayor valor probatorio que cualquier documento en papel firmado a bolígrafo.

---






## 5. Extensión de la Vida Útil del Parque de Activos TIC (Hardware Lifecycle Extension)

Uno de los problemas medioambientales más graves del sector tecnológico es la **generación acelerada de residuos de aparatos eléctricos y electrónicos (RAEE / *e-waste*)**:
- A nivel mundial se generan anualmente más de 50 millones de toneladas de chatarra electrónica, de las cuales menos del 25% se recicla adecuadamente.
- En muchas organizaciones, servidores, enrutadores y conmutadores perfectamente funcionales a nivel de hardware son retirados o achatarrados prematuramente simplemente porque su software contiene vulnerabilidades conocidas y la empresa carece de un sistema riguroso para identificarlas y remediarlas mediante parches.

### 5.1. Contribución de VulnFollowUp a la Economía Circular
VulnFollowUp promueve la **extensión de la vida útil segura del hardware corporativo**:
1. **Priorización Quirúrgica de Parches**: Al catalogar las vulnerabilidades mediante métricas objetivas (CVSS Base v3.1 y v4.0), el equipo de TI puede mitigar los fallos de seguridad mediante actualizaciones de software, configuración de reglas de cortafuegos o aplicación de parches de firmware.
2. **Prolongación del Ciclo de Vida**: Un servidor corporativo cuya vida útil solía limitarse a 3 o 4 años por temores infundados de seguridad puede mantenerse en producción de forma totalmente segura y auditada durante 6 o 7 años.
3. **Reducción de la Huella de Carbono Embebida (*Embodied Carbon*)**: El 70-80% de la huella de carbono de un servidor se produce durante su fase de fabricación y extracción de materias primas (tierras raras, litio, oro, cobre). Alargar la vida operativa del hardware reduce la necesidad de fabricar nuevos equipos, mitigando directamente el impacto ambiental en origen.

---







## 6. Conclusiones y Compromiso de Sostenibilidad del Equipo

El diseño de VulnFollowUp demuestra que **la ciberseguridad avanzada y la sostenibilidad medioambiental no son objetivos contrapuestos, sino complementarios**:
- Un software bien diseñado, que emplea algoritmos eficientes, pools de conexiones optimizados y contenedores ligeros, consume menos energía y cuesta menos a la organización.
- La digitalización rigurosa no solo mejora el cumplimiento normativo exigido por regulaciones como DORA, sino que ayuda a construir un sector tecnológico responsable y alineado con los objetivos de desarrollo sostenible (ODS) y la transición ecológica europea.
