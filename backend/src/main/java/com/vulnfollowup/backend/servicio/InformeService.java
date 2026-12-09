package com.vulnfollowup.backend.servicio;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.vulnfollowup.backend.config.SecurityContextHelper;
import com.vulnfollowup.backend.dao.ActivoDao;
import com.vulnfollowup.backend.dao.HallazgoDao;
import com.vulnfollowup.backend.dao.UsuarioDao;
import com.vulnfollowup.backend.dao.VulnerabilidadDao;
import com.vulnfollowup.backend.dto.InformeEstadoDto;
import com.vulnfollowup.backend.dto.InformeMetricasDto;
import com.vulnfollowup.backend.dto.InformeRequestDto;
import com.vulnfollowup.backend.modelo.Activo;
import com.vulnfollowup.backend.modelo.Hallazgo;
import com.vulnfollowup.backend.modelo.Usuario;
import com.vulnfollowup.backend.modelo.Vulnerabilidad;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Servicio concurrente para la generación asíncrona de informes ejecutivos (PDF con OpenPDF o CSV).
 * <p>
 * Implementa el patrón Productor–Consumidor sobre utilidades concurrentes de Java sin bloques {@code synchronized}:
 * </p>
 * <ul>
 *   <li>Cola acotada {@link ArrayBlockingQueue} de capacidad 5 como búfer de entrada.</li>
 *   <li>Hilo dedicado {@code Hilo-Despachador} que consume con {@code take()} y delega en un {@link ThreadPoolExecutor}
 *       (2 hilos workers + cola interna de 2 + política {@link ThreadPoolExecutor.CallerRunsPolicy} para contrapresión).</li>
 *   <li>{@link ConcurrentHashMap} con registro inmutable {@code record} y operaciones atómicas {@code compute} de grano fino
 *       (CAS + bloqueo por nodo) para estado/resultado de informes (máx. 50 en caché) y emisores {@link SseEmitter}.</li>
 *   <li>Contadores {@link AtomicInteger} para métricas concurrentes en tiempo real.</li>
 * </ul>
 */
@Service
public class InformeService {

    private static final Logger log = LoggerFactory.getLogger(InformeService.class);

    public static final int CAPACIDAD_COLA = 5;
    private static final int POOL_WORKERS = 2;
    private static final int POOL_COLA_INTERNA = 2;
    private static final int MAX_INFORMES_MEMORIA = 50;
    private static final int MAX_TITULO_LEN = 150;
    private static final long TIMEOUT_SSE_MS = 120_000L;
    private static final String TITULO_POR_DEFECTO = "Informe de Seguimiento de Vulnerabilidades y Hallazgos - VulnFollowUp";

    private static final Set<String> FORMATOS_VALIDOS = Set.of("PDF", "CSV");
    private static final Set<String> ESTADOS_HALLAZGO_VALIDOS = Set.of(
            "ABIERTO", "EN_REVISION", "EN_REMEDIACION", "RESUELTO", "FALSO_POSITIVO", "RIESGO_ACEPTADO"
    );
    private static final Set<String> SEVERIDADES_VALIDAS = Set.of(
            "INFORMATIVA", "BAJA", "MEDIA", "ALTA", "CRITICA"
    );

    private final ActivoDao activoDao;
    private final VulnerabilidadDao vulnerabilidadDao;
    private final HallazgoDao hallazgoDao;
    private final UsuarioDao usuarioDao;

    private final BlockingQueue<UUID> colaPendientes = new ArrayBlockingQueue<>(CAPACIDAD_COLA);
    private final ConcurrentHashMap<UUID, RegistroInforme> informes = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<UUID, List<SseEmitter>> emisoresSse = new ConcurrentHashMap<>();
    private final ConcurrentLinkedDeque<UUID> ordenCreacion = new ConcurrentLinkedDeque<>();

    private final AtomicInteger totalSolicitados = new AtomicInteger(0);
    private final AtomicInteger generandoActivos = new AtomicInteger(0);
    private final AtomicInteger completados = new AtomicInteger(0);
    private final AtomicInteger fallidos = new AtomicInteger(0);
    private final AtomicInteger rechazadosPorColaLlena = new AtomicInteger(0);

    private final ThreadPoolExecutor workerPool;
    private Thread despachadorThread;
    private volatile boolean ejecutando = true;

    public InformeService(
            ActivoDao activoDao,
            VulnerabilidadDao vulnerabilidadDao,
            HallazgoDao hallazgoDao,
            UsuarioDao usuarioDao
    ) {
        this.activoDao = activoDao;
        this.vulnerabilidadDao = vulnerabilidadDao;
        this.hallazgoDao = hallazgoDao;
        this.usuarioDao = usuarioDao;

        AtomicInteger workerSeq = new AtomicInteger(1);
        ThreadFactory factory = r -> {
            Thread t = new Thread(r, "informe-worker-" + workerSeq.getAndIncrement());
            t.setDaemon(true);
            return t;
        };
        this.workerPool = new ThreadPoolExecutor(
                POOL_WORKERS,
                POOL_WORKERS,
                60L,
                TimeUnit.SECONDS,
                new LinkedBlockingQueue<>(POOL_COLA_INTERNA),
                factory,
                new ThreadPoolExecutor.CallerRunsPolicy()
        );
    }

    /**
     * Inicia el hilo dedicado {@code Hilo-Despachador} encargado de extraer peticiones de la cola acotada.
     */
    @PostConstruct
    public void iniciarDespachador() {
        if (despachadorThread != null && despachadorThread.isAlive()) {
            return;
        }
        ejecutando = true;
        despachadorThread = new Thread(this::bucleDespachador, "Hilo-Despachador");
        despachadorThread.setDaemon(true);
        despachadorThread.start();
        log.info("Motor concurrente de informes iniciado (cola={}, pool={}, colaPool={}).",
                CAPACIDAD_COLA, POOL_WORKERS, POOL_COLA_INTERNA);
    }

    /**
     * Detiene ordenadamente el hilo despachador y el pool de workers al apagar la aplicación.
     */
    @PreDestroy
    public void detenerDespachador() {
        ejecutando = false;
        if (despachadorThread != null) {
            despachadorThread.interrupt();
        }
        workerPool.shutdown();
        try {
            if (!workerPool.awaitTermination(5, TimeUnit.SECONDS)) {
                workerPool.shutdownNow();
            }
        } catch (InterruptedException e) {
            workerPool.shutdownNow();
            Thread.currentThread().interrupt();
        }
        emisoresSse.values().forEach(lista -> lista.forEach(SseEmitter::complete));
        emisoresSse.clear();
    }

    /**
     * Valida la solicitud, resuelve el usuario solicitante mediante {@link SecurityContextHelper}
     * y la encola de forma no bloqueante en {@link ArrayBlockingQueue} (máx. 5 en espera).
     *
     * @param request parámetros opcionales del informe (formato {@code PDF} o {@code CSV}, filtros y título).
     * @return estado inicial {@link InformeEstadoDto} en estado {@code EN_COLA} con el UUID asignado.
     * @throws ResponseStatusException {@code 400 Bad Request} por formato/filtros/título inválidos
     *                                 o {@code 429 Too Many Requests} si la cola acotada está llena.
     */
    public InformeEstadoDto solicitarInforme(InformeRequestDto request) {
        String formato = normalizarFormato(request != null ? request.formato() : null);
        String estadoFiltro = normalizarOpcional(
                request != null ? request.estadoHallazgo() : null,
                ESTADOS_HALLAZGO_VALIDOS,
                "estadoHallazgo"
        );
        String severidadFiltro = normalizarOpcional(
                request != null ? request.severidad() : null,
                SEVERIDADES_VALIDAS,
                "severidad"
        );
        String titulo = normalizarTitulo(request != null ? request.titulo() : null);

        Long usuarioId = SecurityContextHelper.resolveAuthenticatedUserId(usuarioDao, null);
        String nombreUsuario = (usuarioId != null)
                ? usuarioDao.findById(usuarioId).map(Usuario::getNombreUsuario).orElse("Usuario #" + usuarioId)
                : "sistema";

        UUID id = UUID.randomUUID();
        String extension = formato.toLowerCase(Locale.ROOT);
        String nombreArchivo = "informe-vulnfollowup-" + id.toString().substring(0, 8) + "." + extension;

        RegistroInforme registro = RegistroInforme.enCola(
                id,
                formato,
                titulo,
                estadoFiltro,
                severidadFiltro,
                usuarioId,
                nombreUsuario,
                nombreArchivo,
                OffsetDateTime.now(ZoneOffset.UTC)
        );

        // Registrar en ConcurrentHashMap antes de offer() evita que un worker ultrarrápido arranque sin entrada previa
        informes.put(id, registro);
        if (!colaPendientes.offer(id)) {
            informes.remove(id);
            rechazadosPorColaLlena.incrementAndGet();
            throw new ResponseStatusException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "La cola de generación de informes está llena (máximo " + CAPACIDAD_COLA + " en espera). Inténtalo de nuevo."
            );
        }

        ordenCreacion.addLast(id);
        purgarExcedenteMemoria();
        totalSolicitados.incrementAndGet();
        return registro.toDto();
    }

    /**
     * Consulta el estado actual de un informe almacenado en caché concurrente por su UUID.
     *
     * @param id identificador único UUID del informe.
     * @return DTO {@link InformeEstadoDto} con el estado actual y metadatos disponibles.
     * @throws ResponseStatusException {@code 400 Bad Request} si {@code id} es nulo o {@code 404 Not Found} si no existe en memoria.
     */
    public InformeEstadoDto obtenerEstado(UUID id) {
        return obtenerRegistro(id).toDto();
    }

    /**
     * Suscribe al cliente a eventos SSE ({@code informe-listo}) para un informe concreto.
     * Usa {@code ConcurrentHashMap.compute} sobre el nodo de {@code id} para evitar condiciones de carrera sin lock global;
     * si el informe ya finalizó ({@code COMPLETADO} o {@code FALLIDO}), emite el evento final de inmediato.
     *
     * @param id identificador único UUID del informe observado.
     * @return emisor {@link SseEmitter} configurado con timeout de 120 segundos.
     * @throws ResponseStatusException {@code 400 Bad Request} si {@code id} es nulo o {@code 404 Not Found} si el informe no existe.
     */
    public SseEmitter suscribirEventos(UUID id) {
        if (id == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El identificador del informe es obligatorio.");
        }
        SseEmitter emitter = new SseEmitter(TIMEOUT_SSE_MS);
        var yaFinalizado = new AtomicReference<InformeEstadoDto>();

        informes.compute(id, (k, actual) -> {
            if (actual == null) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No existe ningún informe con ID " + id + ".");
            }
            if ("COMPLETADO".equals(actual.estado()) || "FALLIDO".equals(actual.estado())) {
                yaFinalizado.set(actual.toDto());
            } else {
                emisoresSse.computeIfAbsent(id, unused -> new CopyOnWriteArrayList<>()).add(emitter);
            }
            return actual;
        });

        InformeEstadoDto estadoFinal = yaFinalizado.get();
        if (estadoFinal != null) {
            enviarEventoYCompletar(emitter, estadoFinal);
            return emitter;
        }

        emitter.onCompletion(() -> eliminarEmisor(id, emitter));
        emitter.onTimeout(() -> {
            eliminarEmisor(id, emitter);
            emitter.complete();
        });
        emitter.onError(ex -> eliminarEmisor(id, emitter));
        return emitter;
    }

    /**
     * Obtiene el contenido binario y los metadatos HTTP de un informe finalizado para su descarga.
     *
     * @param id identificador único UUID del informe solicitado.
     * @return registro {@link ArchivoDescarga} con los bytes generados, nombre de fichero y {@link MediaType}.
     * @throws ResponseStatusException {@code 404 Not Found} si no existe o {@code 409 Conflict} si aún no está en estado {@code COMPLETADO}.
     */
    public ArchivoDescarga obtenerArchivoParaDescarga(UUID id) {
        RegistroInforme registro = obtenerRegistro(id);
        if (!"COMPLETADO".equals(registro.estado()) || registro.contenido() == null) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El informe '" + id + "' no está disponible para descarga (estado actual: " + registro.estado() + ")."
            );
        }
        MediaType mediaType = "PDF".equals(registro.formato())
                ? MediaType.APPLICATION_PDF
                : MediaType.parseMediaType("text/csv; charset=UTF-8");
        return new ArchivoDescarga(registro.contenido(), registro.nombreArchivo(), mediaType);
    }

    /**
     * Devuelve una instantánea con las métricas concurrentes de la cola acotada, el pool de workers
     * y los contadores atómicos de ejecución.
     *
     * @return objeto {@link InformeMetricasDto} con los contadores y tamaños actuales.
     */
    public InformeMetricasDto obtenerMetricas() {
        return new InformeMetricasDto(
                totalSolicitados.get(),
                colaPendientes.size(),
                generandoActivos.get(),
                completados.get(),
                fallidos.get(),
                rechazadosPorColaLlena.get(),
                CAPACIDAD_COLA,
                workerPool.getActiveCount(),
                workerPool.getMaximumPoolSize(),
                informes.size()
        );
    }

    private void bucleDespachador() {
        while (ejecutando && !Thread.currentThread().isInterrupted()) {
            try {
                UUID informeId = colaPendientes.take();
                try {
                    workerPool.execute(() -> procesarInforme(informeId));
                } catch (RuntimeException ex) {
                    marcarFallo(informeId, "No se pudo asignar un hilo trabajador al informe.");
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
    }

    private void procesarInforme(UUID id) {
        RegistroInforme registro = informes.computeIfPresent(id, (k, actual) -> actual.conGenerando());
        if (registro == null) {
            return;
        }

        generandoActivos.incrementAndGet();
        try {
            DatosInforme datos = recopilarDatos(registro.estadoFiltro(), registro.severidadFiltro());
            byte[] bytes = "PDF".equals(registro.formato())
                    ? generarPdf(registro, datos)
                    : generarCsv(registro, datos);

            var emisoresRef = new AtomicReference<List<SseEmitter>>();
            var dtoFinalRef = new AtomicReference<InformeEstadoDto>();

            informes.computeIfPresent(id, (k, actual) -> {
                RegistroInforme completado = actual.conCompletado(bytes, OffsetDateTime.now(ZoneOffset.UTC));
                completados.incrementAndGet();
                dtoFinalRef.set(completado.toDto());
                emisoresRef.set(emisoresSse.remove(id));
                return completado;
            });

            notificarTodos(emisoresRef.get(), dtoFinalRef.get());
            log.info("Informe {} ({}) completado ({} bytes).", id, registro.formato(), bytes.length);

        } catch (Exception e) {
            log.error("Error generando informe {}: {}", id, e.getMessage());
            marcarFallo(id, "Error interno durante la generación del informe.");
        } finally {
            generandoActivos.decrementAndGet();
        }
    }

    private void marcarFallo(UUID id, String detalle) {
        var emisoresRef = new AtomicReference<List<SseEmitter>>();
        var dtoFinalRef = new AtomicReference<InformeEstadoDto>();

        informes.computeIfPresent(id, (k, actual) -> {
            RegistroInforme fallido = actual.conFallido(detalle, OffsetDateTime.now(ZoneOffset.UTC));
            fallidos.incrementAndGet();
            dtoFinalRef.set(fallido.toDto());
            emisoresRef.set(emisoresSse.remove(id));
            return fallido;
        });

        notificarTodos(emisoresRef.get(), dtoFinalRef.get());
    }

    private void notificarTodos(List<SseEmitter> emisores, InformeEstadoDto dto) {
        if (emisores == null || emisores.isEmpty() || dto == null) {
            return;
        }
        for (SseEmitter emitter : emisores) {
            enviarEventoYCompletar(emitter, dto);
        }
    }

    private void eliminarEmisor(UUID id, SseEmitter emitter) {
        List<SseEmitter> lista = emisoresSse.get(id);
        if (lista != null) {
            lista.remove(emitter);
            if (lista.isEmpty()) {
                emisoresSse.remove(id, lista);
            }
        }
    }

    private void enviarEventoYCompletar(SseEmitter emitter, InformeEstadoDto dto) {
        try {
            emitter.send(SseEmitter.event()
                    .name("informe-listo")
                    .id(dto.id().toString())
                    .data(dto));
            emitter.complete();
        } catch (IOException | IllegalStateException e) {
            emitter.completeWithError(e);
        }
    }

    private DatosInforme recopilarDatos(String estadoFiltro, String severidadFiltro) {
        List<Activo> activos = activoDao.findAll();
        List<Vulnerabilidad> vulnerabilidades = vulnerabilidadDao.findAll();
        List<Hallazgo> hallazgos = hallazgoDao.findAll();

        Map<Long, Activo> activosPorId = activos.stream()
                .collect(Collectors.toMap(Activo::getId, Function.identity(), (a, b) -> a));
        Map<Long, Vulnerabilidad> vulnsPorId = vulnerabilidades.stream()
                .collect(Collectors.toMap(Vulnerabilidad::getId, Function.identity(), (a, b) -> a));

        List<FilaInforme> filas = hallazgos.stream()
                .map(h -> construirFila(h, activosPorId.get(h.getActivoId()), vulnsPorId.get(h.getVulnerabilidadId())))
                .filter(f -> estadoFiltro == null || estadoFiltro.equalsIgnoreCase(f.estado()))
                .filter(f -> severidadFiltro == null || severidadFiltro.equalsIgnoreCase(f.severidad()))
                .toList();

        Map<String, Long> porEstado = filas.stream()
                .collect(Collectors.groupingBy(FilaInforme::estado, LinkedHashMap::new, Collectors.counting()));
        Map<String, Long> porSeveridad = filas.stream()
                .collect(Collectors.groupingBy(FilaInforme::severidad, LinkedHashMap::new, Collectors.counting()));

        return new DatosInforme(
                activos.size(),
                vulnerabilidades.size(),
                filas,
                porEstado,
                porSeveridad
        );
    }

    private FilaInforme construirFila(Hallazgo h, Activo activo, Vulnerabilidad vuln) {
        String nombreActivo = activo != null ? activo.getNombre() : "Activo #" + h.getActivoId();
        String criticidadActivo = activo != null && activo.getCriticidad() != null ? activo.getCriticidad() : "N/D";
        String cve = vuln != null ? vuln.getCveId() : "Vuln #" + h.getVulnerabilidadId();
        String cvss = vuln != null && vuln.getPuntuacionCvss() != null ? String.valueOf(vuln.getPuntuacionCvss()) : "N/D";
        String severidad = vuln != null && vuln.getSeveridad() != null ? vuln.getSeveridad() : "N/D";
        String estado = h.getEstado() != null ? h.getEstado() : "N/D";
        String prioridad = h.getPrioridad() != null ? h.getPrioridad() : "N/D";
        String fechaLimite = h.getFechaLimite() != null ? h.getFechaLimite().toString() : "Sin fecha";

        return new FilaInforme(
                h.getId(),
                nombreActivo,
                criticidadActivo,
                cve,
                cvss,
                severidad,
                estado,
                prioridad,
                fechaLimite
        );
    }

    private byte[] generarPdf(RegistroInforme registro, DatosInforme datos) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document document = new Document(PageSize.A4.rotate(), 32, 32, 36, 36);
        try {
            PdfWriter.getInstance(document, out);
            document.open();

            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16, new Color(15, 23, 42));
            Font sectionFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, new Color(15, 118, 110));
            Font metaFont = FontFactory.getFont(FontFactory.HELVETICA, 9, Color.DARK_GRAY);
            Font headerFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, Color.WHITE);
            Font cellFont = FontFactory.getFont(FontFactory.HELVETICA, 8.5f, Color.BLACK);

            Paragraph title = new Paragraph(registro.titulo(), titleFont);
            title.setSpacingAfter(6f);
            document.add(title);

            String fechaFmt = DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(registro.creadoEn());
            String filtrosTxt = "Estado: " + (registro.estadoFiltro() != null ? registro.estadoFiltro() : "Todos")
                    + " | Severidad: " + (registro.severidadFiltro() != null ? registro.severidadFiltro() : "Todas");

            Paragraph meta = new Paragraph(
                    "ID: " + registro.id()
                            + "   |   Solicitado por: " + registro.solicitadoPorNombre()
                            + "   |   Fecha UTC: " + fechaFmt + "\n"
                            + "Filtros aplicados -> " + filtrosTxt,
                    metaFont
            );
            meta.setSpacingAfter(12f);
            document.add(meta);

            Paragraph kpiTitle = new Paragraph("Resumen Ejecutivo (KPIs en tiempo real)", sectionFont);
            kpiTitle.setSpacingAfter(4f);
            document.add(kpiTitle);

            Paragraph kpis = new Paragraph(
                    "Activos en inventario: " + datos.totalActivos()
                            + "   |   Vulnerabilidades en catálogo: " + datos.totalVulnerabilidades()
                            + "   |   Hallazgos incluidos en informe: " + datos.filas().size() + "\n"
                            + "Distribución por estado: " + datos.porEstado() + "\n"
                            + "Distribución por severidad: " + datos.porSeveridad(),
                    metaFont
            );
            kpis.setSpacingAfter(12f);
            document.add(kpis);

            Paragraph tableTitle = new Paragraph("Detalle de Hallazgos y Riesgo Asociado", sectionFont);
            tableTitle.setSpacingAfter(6f);
            document.add(tableTitle);

            PdfPTable table = new PdfPTable(new float[]{1.0f, 2.8f, 1.5f, 2.0f, 1.0f, 1.5f, 1.8f, 1.3f, 1.5f});
            table.setWidthPercentage(100);
            table.setHeaderRows(1);

            String[] headers = {"ID", "Activo", "Criticidad", "CVE", "CVSS", "Severidad", "Estado", "Prioridad", "Fecha límite"};
            Color headerBg = new Color(15, 23, 42);
            for (String h : headers) {
                PdfPCell cell = new PdfPCell(new Phrase(h, headerFont));
                cell.setBackgroundColor(headerBg);
                cell.setPadding(5f);
                cell.setHorizontalAlignment(Element.ALIGN_LEFT);
                table.addCell(cell);
            }

            if (datos.filas().isEmpty()) {
                PdfPCell emptyCell = new PdfPCell(new Phrase("No existen hallazgos que coincidan con los filtros aplicados.", cellFont));
                emptyCell.setColspan(headers.length);
                emptyCell.setPadding(8f);
                emptyCell.setHorizontalAlignment(Element.ALIGN_CENTER);
                table.addCell(emptyCell);
            } else {
                for (FilaInforme f : datos.filas()) {
                    agregarCelda(table, String.valueOf(f.hallazgoId()), cellFont);
                    agregarCelda(table, f.activoNombre(), cellFont);
                    agregarCelda(table, f.activoCriticidad(), cellFont);
                    agregarCelda(table, f.cveId(), cellFont);
                    agregarCelda(table, f.cvss(), cellFont);
                    agregarCelda(table, f.severidad(), cellFont);
                    agregarCelda(table, f.estado(), cellFont);
                    agregarCelda(table, f.prioridad(), cellFont);
                    agregarCelda(table, f.fechaLimite(), cellFont);
                }
            }

            document.add(table);
        } catch (DocumentException e) {
            throw new IllegalStateException("Error construyendo el documento PDF con OpenPDF.", e);
        } finally {
            document.close();
        }
        return out.toByteArray();
    }

    private void agregarCelda(PdfPTable table, String texto, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(texto != null ? texto : "", font));
        cell.setPadding(4f);
        table.addCell(cell);
    }

    private byte[] generarCsv(RegistroInforme registro, DatosInforme datos) {
        StringBuilder sb = new StringBuilder();
        sb.append("# ").append(escaparCsv(registro.titulo())).append('\n');
        sb.append("# ID=").append(registro.id())
                .append(";Solicitante=").append(escaparCsv(registro.solicitadoPorNombre()))
                .append(";Activos=").append(datos.totalActivos())
                .append(";Vulnerabilidades=").append(datos.totalVulnerabilidades())
                .append(";Hallazgos=").append(datos.filas().size()).append('\n');
        sb.append("hallazgo_id,activo,criticidad_activo,cve_id,puntuacion_cvss,severidad,estado,prioridad,fecha_limite\n");
        for (FilaInforme f : datos.filas()) {
            sb.append(f.hallazgoId()).append(',')
                    .append(escaparCsv(f.activoNombre())).append(',')
                    .append(escaparCsv(f.activoCriticidad())).append(',')
                    .append(escaparCsv(f.cveId())).append(',')
                    .append(escaparCsv(f.cvss())).append(',')
                    .append(escaparCsv(f.severidad())).append(',')
                    .append(escaparCsv(f.estado())).append(',')
                    .append(escaparCsv(f.prioridad())).append(',')
                    .append(escaparCsv(f.fechaLimite())).append('\n');
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    private String escaparCsv(String valor) {
        if (valor == null) {
            return "";
        }
        String seguro = valor;
        if (!seguro.isEmpty()) {
            char primero = seguro.charAt(0);
            // Protección OWASP (CWE-1236) frente a CSV / Formula Injection en Excel/Calc
            if (primero == '=' || primero == '+' || primero == '-' || primero == '@' || primero == '\t' || primero == '\r') {
                seguro = "'" + seguro;
            }
        }
        boolean necesitaComillas = seguro.contains(",") || seguro.contains("\"") || seguro.contains("\n") || seguro.contains("\r");
        if (!necesitaComillas) {
            return seguro;
        }
        return "\"" + seguro.replace("\"", "\"\"") + "\"";
    }

    private RegistroInforme obtenerRegistro(UUID id) {
        if (id == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El identificador del informe es obligatorio.");
        }
        RegistroInforme registro = informes.get(id);
        if (registro == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No existe ningún informe con ID " + id + ".");
        }
        return registro;
    }

    private void purgarExcedenteMemoria() {
        while (informes.size() > MAX_INFORMES_MEMORIA) {
            UUID masAntiguo = ordenCreacion.pollFirst();
            if (masAntiguo == null) {
                break;
            }
            informes.remove(masAntiguo);
            List<SseEmitter> listaAntigua = emisoresSse.remove(masAntiguo);
            if (listaAntigua != null) {
                listaAntigua.forEach(SseEmitter::complete);
            }
        }
    }

    private String normalizarTitulo(String rawTitulo) {
        if (rawTitulo == null || rawTitulo.isBlank()) {
            return TITULO_POR_DEFECTO;
        }
        String limpio = rawTitulo.replace('\r', ' ').replace('\n', ' ').trim();
        if (limpio.length() > MAX_TITULO_LEN) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El título del informe no puede superar " + MAX_TITULO_LEN + " caracteres."
            );
        }
        return limpio;
    }

    private String normalizarFormato(String rawFormato) {
        if (rawFormato == null || rawFormato.isBlank()) {
            return "PDF";
        }
        String normalizado = rawFormato.trim().toUpperCase(Locale.ROOT);
        if (!FORMATOS_VALIDOS.contains(normalizado)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Formato no válido ('" + normalizado + "'). Formatos soportados: " + FORMATOS_VALIDOS
            );
        }
        return normalizado;
    }

    private String normalizarOpcional(String raw, Set<String> permitidos, String campo) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String normalizado = raw.trim().toUpperCase(Locale.ROOT);
        if (!permitidos.contains(normalizado)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Valor no válido para '" + campo + "': '" + normalizado + "'. Permitidos: " + permitidos
            );
        }
        return normalizado;
    }

    /**
     * Resultado binario inmutable preparado para descarga HTTP en {@link com.vulnfollowup.backend.controller.InformeController}.
     *
     * @param contenido bytes generados del documento PDF o CSV.
     * @param nombreArchivo nombre sugerido para la cabecera {@code Content-Disposition}.
     * @param mediaType tipo MIME correspondiente al formato del informe.
     */
    public record ArchivoDescarga(byte[] contenido, String nombreArchivo, MediaType mediaType) {
    }

    private record FilaInforme(
            Long hallazgoId,
            String activoNombre,
            String activoCriticidad,
            String cveId,
            String cvss,
            String severidad,
            String estado,
            String prioridad,
            String fechaLimite
    ) {
    }

    private record DatosInforme(
            int totalActivos,
            int totalVulnerabilidades,
            List<FilaInforme> filas,
            Map<String, Long> porEstado,
            Map<String, Long> porSeveridad
    ) {
    }

    /** Registro inmutable de estado y contenido binario de un informe en memoria. */
    private record RegistroInforme(
            UUID id,
            String formato,
            String titulo,
            String estadoFiltro,
            String severidadFiltro,
            Long solicitadoPor,
            String solicitadoPorNombre,
            String nombreArchivo,
            OffsetDateTime creadoEn,
            String estado,
            byte[] contenido,
            Long tamanoBytes,
            String mensajeError,
            OffsetDateTime finalizadoEn
    ) {
        private static RegistroInforme enCola(
                UUID id, String formato, String titulo, String estadoFiltro, String severidadFiltro,
                Long solicitadoPor, String solicitadoPorNombre, String nombreArchivo, OffsetDateTime creadoEn) {
            return new RegistroInforme(
                    id, formato, titulo, estadoFiltro, severidadFiltro,
                    solicitadoPor, solicitadoPorNombre, nombreArchivo, creadoEn,
                    "EN_COLA", null, null, null, null
            );
        }

        private RegistroInforme conGenerando() {
            return new RegistroInforme(
                    id, formato, titulo, estadoFiltro, severidadFiltro,
                    solicitadoPor, solicitadoPorNombre, nombreArchivo, creadoEn,
                    "GENERANDO", contenido, tamanoBytes, mensajeError, finalizadoEn
            );
        }

        private RegistroInforme conCompletado(byte[] bytes, OffsetDateTime fin) {
            return new RegistroInforme(
                    id, formato, titulo, estadoFiltro, severidadFiltro,
                    solicitadoPor, solicitadoPorNombre, nombreArchivo, creadoEn,
                    "COMPLETADO", bytes, (long) bytes.length, null, fin
            );
        }

        private RegistroInforme conFallido(String detalle, OffsetDateTime fin) {
            return new RegistroInforme(
                    id, formato, titulo, estadoFiltro, severidadFiltro,
                    solicitadoPor, solicitadoPorNombre, nombreArchivo, creadoEn,
                    "FALLIDO", null, null, detalle, fin
            );
        }

        private InformeEstadoDto toDto() {
            return new InformeEstadoDto(
                    id, formato, titulo, estado, solicitadoPor, solicitadoPorNombre,
                    nombreArchivo, tamanoBytes, mensajeError, creadoEn, finalizadoEn
            );
        }
    }
}
