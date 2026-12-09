package com.vulnfollowup.backend.servicio;


import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vulnfollowup.backend.config.SecurityContextHelper;
import com.vulnfollowup.backend.dao.ImportacionLoteDao;
import com.vulnfollowup.backend.dao.UsuarioDao;
import com.vulnfollowup.backend.dao.VulnerabilidadDao;
import com.vulnfollowup.backend.dto.ImportacionLoteResponseDto;
import com.vulnfollowup.backend.dto.VulnerabilidadImportItemDto;
import com.vulnfollowup.backend.modelo.ImportacionLote;
import com.vulnfollowup.backend.modelo.Vulnerabilidad;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import javax.sql.DataSource;
import java.io.IOException;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.Executor;
import java.util.regex.Pattern;

/**
 * Servicio de importación masiva JSON en segundo plano mediante concurrencia y transacciones JDBC.
 * <ul>
 *   <li>Valida la sintaxis JSON y el esquema antes de abrir conexión con PostgreSQL ({@code 400 Bad Request} si es inválido).</li>
 *   <li>Registra el lote en estado {@code EN_PROCESO} identificando al usuario real vía {@link SecurityContextHelper}.</li>
 *   <li>Aplica política atómica todo o nada ({@code setAutoCommit(false)} con {@code commit} o {@code rollback} completo) en {@code importacionExecutor}.</li>
 * </ul>
 */
@Service
public class ImportacionLoteService {

    private static final Logger log = LoggerFactory.getLogger(ImportacionLoteService.class);
    private final UsuarioDao usuarioDao;

    private static final Pattern PATRON_CVE = Pattern.compile("^(CVE-\\d{4}-\\d{4,}|VFU-[A-Z0-9-]+)$");
    private static final Pattern PATRON_VECTOR_CVSS = Pattern.compile("^CVSS:(3\\.1|4\\.0)(/[A-Z]{1,2}:[A-Z])+$");
    private static final Set<String> VERSIONES_CVSS = Set.of("3.1", "4.0");

    private final ImportacionLoteDao importacionLoteDao;
    private final VulnerabilidadDao vulnerabilidadDao;
    private final DataSource dataSource;
    private final ObjectMapper objectMapper;
    private final Executor importacionExecutor;

    public ImportacionLoteService(
        UsuarioDao usuarioDao, ImportacionLoteDao importacionLoteDao,
        VulnerabilidadDao vulnerabilidadDao,
        DataSource dataSource,
        ObjectMapper objectMapper,
        @Qualifier("importacionExecutor") Executor importacionExecutor
    ) {
        this.usuarioDao = usuarioDao;
        this.importacionLoteDao = importacionLoteDao;
        this.vulnerabilidadDao = vulnerabilidadDao;
        this.dataSource = dataSource;
        this.objectMapper = objectMapper;
        this.importacionExecutor = importacionExecutor;
    }

    /**
     * Valida el fichero JSON recibido, resuelve el usuario autenticado mediante {@link SecurityContextHelper},
     * crea el registro de lote {@code EN_PROCESO} y encola la carga asíncrona.
     *
     * @param file archivo JSON multipart con el listado de vulnerabilidades a importar.
     * @param ejecutadoPor identificador de respaldo empleado únicamente fuera de peticiones HTTP autenticadas.
     * @return estado inicial del lote recién registrado ({@code EN_PROCESO}).
     */
    public ImportacionLoteResponseDto iniciarImportacionVulnerabilidades(MultipartFile file, Long ejecutadoPor) {
        validarArchivoNoVacio(file);
        String nombreFichero = sanitizarNombreFichero(file.getOriginalFilename());
        List<VulnerabilidadImportItemDto> registros = parsearJsonVulnerabilidades(file);


        //Nos aseguramos que el ID es el mismo que se ha autenticado y que no ha sido manipulado por el usuario
        Long ejecutadoPorReal = SecurityContextHelper.resolveAuthenticatedUserId(usuarioDao, ejecutadoPor);

        //Creamos el registro inicial en BD (estado EN_PROCESO) y delegamos la carga al hilo.
        var lote = importacionLoteDao.crear(new ImportacionLote(nombreFichero, ejecutadoPorReal));
        log.info("Lote ID {} ('{}') aceptado con {} registros. Delegando a hilo en segundo plano...",
                lote.getId(), nombreFichero, registros.size());

        importacionExecutor.execute(() -> procesarLoteTransaccional(lote, registros));

        return ImportacionLoteResponseDto.desdeModelo(lote);
    }

    /**
     * Recupera el historial completo de lotes de importación ordenados de más reciente a más antiguo.
     *
     * @return listado de lotes de importación registrados.
     */
    public List<ImportacionLoteResponseDto> listarTodos() {
        return importacionLoteDao.findAll().stream()
                .map(ImportacionLoteResponseDto::desdeModelo)
                .toList();
    }

    /**
     * Busca un lote de importación por su identificador primario.
     *
     * @param id identificador del lote en base de datos.
     * @return {@link Optional} con el lote encontrado, o vacío si no existe.
     */
    public Optional<ImportacionLoteResponseDto> buscarPorId(Long id) {
        return importacionLoteDao.findById(id)
                .map(ImportacionLoteResponseDto::desdeModelo);
    }

    private void procesarLoteTransaccional(ImportacionLote lote, List<VulnerabilidadImportItemDto> registros) {
        int total = registros.size();
        lote.setTotalRegistros(total);

        try (Connection conn = dataSource.getConnection()) {
            conn.setAutoCommit(false);
            try {
                for (int i = 0; i < total; i++) {
                    Vulnerabilidad entidad = validarYConvertir(registros.get(i), i + 1);
                    vulnerabilidadDao.upsert(entidad, conn);
                }

                // Todos los registros superaron validación y SQL -> confirmamos la transacción
                conn.commit();
                lote.setRegistrosExito(total);
                lote.setRegistrosError(0);
                lote.setEstado("COMPLETADO");
                lote.setDetallesError(null);
                log.info("Lote ID {} COMPLETADO: {} registros persistidos con éxito.", lote.getId(), total);

            } catch (Exception e) {
                // Fallo en algún registro -> ROLLBACK atómico (0 registros persistidos)
                ejecutarRollbackSeguro(conn, lote.getId());
                lote.setRegistrosExito(0);
                lote.setRegistrosError(total);
                lote.setEstado("FALLIDO");
                lote.setDetallesError("Transacción revertida (Rollback). " + e.getMessage());
                log.warn("Lote ID {} FALLIDO tras Rollback: {}", lote.getId(), e.getMessage());
            }
        } catch (SQLException e) {
            lote.setRegistrosExito(0);
            lote.setRegistrosError(total);
            lote.setEstado("FALLIDO");
            lote.setDetallesError("Error de conexión con base de datos durante la importación.");
            log.error("Error de conexión JDBC en lote ID {}", lote.getId(), e);
        }

        importacionLoteDao.actualizarResultado(lote);
    }

    private void ejecutarRollbackSeguro(Connection conn, Long loteId) {
        try {
            conn.rollback();
        } catch (SQLException rollbackEx) {
            log.error("Error crítico al ejecutar rollback en lote ID {}", loteId, rollbackEx);
        }
    }

    private void validarArchivoNoVacio(MultipartFile file) {
        Optional.ofNullable(file)
                .filter(f -> !f.isEmpty())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "Debe adjuntar un archivo JSON no vacío en el parámetro 'file'."));
    }

    private String sanitizarNombreFichero(String originalFilename) {
        return Optional.ofNullable(originalFilename)
                .map(name -> Paths.get(name).getFileName().toString().replaceAll("[^a-zA-Z0-9._-]", "_"))
                .filter(name -> !name.isBlank())
                .orElse("lote_sin_nombre.json");
    }

    private List<VulnerabilidadImportItemDto> parsearJsonVulnerabilidades(MultipartFile file) {
        try {
            List<VulnerabilidadImportItemDto> lista = objectMapper.readValue(
                    file.getBytes(),
                    new TypeReference<List<VulnerabilidadImportItemDto>>() {}
            );
            return Optional.ofNullable(lista)
                    .filter(l -> !l.isEmpty())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.BAD_REQUEST, "El archivo JSON no contiene registros para importar."));
        } catch (JsonProcessingException e) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Sintaxis JSON inválida (RFC 8259): el archivo no pudo ser leído.");
        } catch (IOException e) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "No se pudo leer el contenido del archivo subido.");
        }
    }

    private Vulnerabilidad validarYConvertir(VulnerabilidadImportItemDto item, int numeroRegistro) {
        String cve = requireTexto(item.cveId(), "cve_id", numeroRegistro).toUpperCase();
        Optional.of(cve)
                .filter(c -> PATRON_CVE.matcher(c).matches())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Registro #%d: formato de cve_id inválido ('%s').".formatted(numeroRegistro, cve)));

        String titulo = requireTexto(item.titulo(), "titulo", numeroRegistro);
        String descripcion = requireTexto(item.descripcion(), "descripcion", numeroRegistro);

        String version = requireTexto(item.versionCvss(), "version_cvss", numeroRegistro);
        Optional.of(version)
                .filter(VERSIONES_CVSS::contains)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Registro #%d (%s): version_cvss debe ser '3.1' o '4.0'.".formatted(numeroRegistro, cve)));

        String vector = requireTexto(item.vectorCvss(), "vector_cvss", numeroRegistro);
        Optional.of(vector)
                .filter(v -> v.startsWith("CVSS:" + version + "/"))
                .filter(v -> PATRON_VECTOR_CVSS.matcher(v).matches())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Registro #%d (%s): vector_cvss incoherente o malformado para versión %s."
                                .formatted(numeroRegistro, cve, version)));

        double puntuacion = Optional.ofNullable(item.puntuacionCvss())
                .filter(score -> score >= 0.0 && score <= 10.0)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Registro #%d (%s): puntuacion_cvss fuera de rango [0.0 - 10.0]."
                                .formatted(numeroRegistro, cve)));

        String severidad = requireTexto(item.severidad(), "severidad", numeroRegistro).toUpperCase();
        String severidadEsperada = calcularSeveridadEsperada(puntuacion);
        Optional.of(severidad)
                .filter(severidadEsperada::equals)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Registro #%d (%s): severidad '%s' incoherente con puntuación %.1f (esperada: %s)."
                                .formatted(numeroRegistro, cve, severidad, puntuacion, severidadEsperada)));

        LocalDate publicadaEn = parsearFechaOpcional(item.publicadaEn(), numeroRegistro, cve);

        var entidad = new Vulnerabilidad();
        entidad.setCveId(cve);
        entidad.setTitulo(titulo);
        entidad.setDescripcion(descripcion);
        entidad.setVectorCvss(vector);
        entidad.setPuntuacionCvss(puntuacion);
        entidad.setSeveridad(severidad);
        entidad.setPublicadaEn(publicadaEn);
        return entidad;
    }

    private String requireTexto(String valor, String campo, int numeroRegistro) {
        return Optional.ofNullable(valor)
                .map(String::trim)
                .filter(v -> !v.isEmpty())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Registro #%d: el campo obligatorio '%s' es nulo o está vacío.".formatted(numeroRegistro, campo)));
    }

    private String calcularSeveridadEsperada(double puntuacion) {
        return switch (Double.valueOf(puntuacion)) {
            case Double s when s == 0.0 -> "INFORMATIVA";
            case Double s when s <= 3.9 -> "BAJA";
            case Double s when s <= 6.9 -> "MEDIA";
            case Double s when s <= 8.9 -> "ALTA";
            default -> "CRITICA";
        };
    }

    private LocalDate parsearFechaOpcional(String fecha, int numeroRegistro, String cve) {
        return Optional.ofNullable(fecha)
                .map(String::trim)
                .filter(f -> !f.isEmpty())
                .map(f -> {
                    try {
                        return LocalDate.parse(f);
                    } catch (DateTimeParseException e) {
                        throw new IllegalArgumentException(
                                "Registro #%d (%s): fecha 'publicada_en' inválida (use YYYY-MM-DD)."
                                        .formatted(numeroRegistro, cve));
                    }
                })
                .orElse(null);
    }
}
