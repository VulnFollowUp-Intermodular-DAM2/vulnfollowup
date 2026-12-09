package com.vulnfollowup.backend.servicio;

import com.vulnfollowup.backend.config.SecurityContextHelper;
import com.vulnfollowup.backend.dao.EvidenciaDao;
import com.vulnfollowup.backend.dao.HallazgoDao;
import com.vulnfollowup.backend.dao.RemediacionDao;
import com.vulnfollowup.backend.dao.UsuarioDao;
import com.vulnfollowup.backend.dto.EvidenciaRequestDto;
import com.vulnfollowup.backend.dto.EvidenciaResponseDto;
import com.vulnfollowup.backend.modelo.Evidencia;
import com.vulnfollowup.backend.modelo.Remediacion;
import com.vulnfollowup.backend.modelo.Usuario;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Servicio de negocio para el registro, almacenamiento seguro y trazabilidad criptográfica de evidencias.
 * Calcula la huella SHA-256 (64 caracteres hexadecimales) cumpliendo la restricción {@code chk_evidencias_sha256}
 * de PostgreSQL y evitando vulnerabilidades de Path Traversal en nombres de fichero.
 */
@Service
public class EvidenciaService {

    //Patron exacto exigido por PostgreSQL en V004 (chk_evidencias_sha256)
    private static final Pattern PATRON_SHA256 = Pattern.compile("^[a-fA-F0-9]{64}$");

    private final EvidenciaDao evidenciaDao;
    private final HallazgoDao hallazgoDao;
    private final RemediacionDao remediacionDao;
    private final UsuarioDao usuarioDao;

    public EvidenciaService(EvidenciaDao evidenciaDao,
                            HallazgoDao hallazgoDao,
                            RemediacionDao remediacionDao,
                            UsuarioDao usuarioDao) {
        this.evidenciaDao = evidenciaDao;
        this.hallazgoDao = hallazgoDao;
        this.remediacionDao = remediacionDao;
        this.usuarioDao = usuarioDao;
    }

    /**
     * Lista todas las evidencias registradas enriquecidas con el nombre del usuario que las subió.
     *
     * @return lista completa de {@link EvidenciaResponseDto}.
     */
    public List<EvidenciaResponseDto> findAll() {
        return evidenciaDao.findAll().stream()
                .map(this::enriquecerDto)
                .toList();
    }

    /**
     * Busca una evidencia concreta por su identificador primario.
     *
     * @param id clave primaria de la evidencia.
     * @return {@link Optional} con la {@link EvidenciaResponseDto} encontrada, o vacío si no existe.
     */
    public Optional<EvidenciaResponseDto> findById(Long id) {
        return evidenciaDao.findById(id)
                .map(this::enriquecerDto);
    }

    /**
     * Obtiene las evidencias vinculadas a un hallazgo validando primero su existencia.
     *
     * @param hallazgoId identificador del hallazgo consultado.
     * @return lista de {@link EvidenciaResponseDto} asociadas al hallazgo.
     * @throws ResponseStatusException {@code 400 Bad Request} si {@code hallazgoId} es nulo o {@code 404 Not Found} si no existe.
     */
    public List<EvidenciaResponseDto> findByHallazgoId(Long hallazgoId) {
        if (hallazgoId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El ID del hallazgo no puede ser nulo.");
        }
        hallazgoDao.findById(hallazgoId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "El hallazgo con ID " + hallazgoId + " no existe."));

        return evidenciaDao.findByHallazgoId(hallazgoId).stream()
                .map(this::enriquecerDto)
                .toList();
    }

    /**
     * Obtiene las evidencias asociadas a un plan de remediación validando primero su existencia.
     *
     * @param remediacionId identificador de la remediación consultada.
     * @return lista de {@link EvidenciaResponseDto} asociadas a la remediación.
     * @throws ResponseStatusException {@code 400 Bad Request} si {@code remediacionId} es nulo o {@code 404 Not Found} si no existe.
     */
    public List<EvidenciaResponseDto> findByRemediacionId(Long remediacionId) {
        if (remediacionId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El ID de la remediacion no puede ser nulo.");
        }
        remediacionDao.findById(remediacionId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "La remediacion con ID " + remediacionId + " no existe."));

        return evidenciaDao.findByRemediacionId(remediacionId).stream()
                .map(this::enriquecerDto)
                .toList();
    }

    /**
     * Registra una evidencia a partir de una petición JSON ({@code POST /api/v1/evidencias}),
     * calculando el resumen SHA-256 real sobre {@code contenidoBase64}, {@code contenidoTexto} o metadatos canónicos.
     * En peticiones HTTP autenticadas, ignora {@code dto.subidoPor()} y asigna el usuario real
     * mediante {@link SecurityContextHelper#resolveAuthenticatedUserId(UsuarioDao, Long)}.
     *
     * @param dto metadatos y contenido de la evidencia a registrar.
     * @return evidencia persistida con su huella SHA-256 y el nombre de usuario autor.
     */
    public EvidenciaResponseDto registrarEvidencia(EvidenciaRequestDto dto) {
        if (dto == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Los datos de la evidencia son obligatorios.");
        }

        Long subidoPor = SecurityContextHelper.resolveAuthenticatedUserId(usuarioDao, dto.subidoPor());
        validarIntegridadReferencial(dto.hallazgoId(), dto.remediacionId(), subidoPor);

        String nombreLimpio = sanearNombreFichero(dto.nombreFichero());
        String tipoMime = (dto.tipoMime() != null && !dto.tipoMime().isBlank())
                ? dto.tipoMime().trim()
                : null;
        if (tipoMime == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El tipo MIME es obligatorio.");
        }

        byte[] contenidoBytes;
        long tamanoCalculado;

        if (dto.contenidoBase64() != null && !dto.contenidoBase64().isBlank()) {
            try {
                contenidoBytes = Base64.getDecoder().decode(dto.contenidoBase64().trim());
                tamanoCalculado = contenidoBytes.length;
            } catch (IllegalArgumentException e) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "El campo 'contenidoBase64' no contiene un Base64 valido.");
            }
        } else if (dto.contenidoTexto() != null) {
            contenidoBytes = dto.contenidoTexto().getBytes(StandardCharsets.UTF_8);
            tamanoCalculado = contenidoBytes.length;
        } else {
            if (dto.tamanoBytes() == null || dto.tamanoBytes() < 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Debe enviarse 'contenidoBase64', 'contenidoTexto' o un 'tamanoBytes' valido >= 0.");
            }
            tamanoCalculado = dto.tamanoBytes();
            String payloadCanonico = dto.hallazgoId() + "|" + nombreLimpio + "|" + tipoMime + "|" + tamanoCalculado;
            contenidoBytes = payloadCanonico.getBytes(StandardCharsets.UTF_8);
        }

        String hashSha256 = calcularSha256(contenidoBytes);
        if (!PATRON_SHA256.matcher(hashSha256).matches()) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "El hash SHA-256 generado no cumple el formato hexadecimal esperado de 64 caracteres.");
        }

        String ruta = construirRutaLogica(dto.rutaAlmacenamiento(), nombreLimpio);

        Evidencia nueva = new Evidencia(
                dto.hallazgoId(),
                dto.remediacionId(),
                nombreLimpio,
                hashSha256,
                tipoMime,
                ruta,
                tamanoCalculado,
                subidoPor
        );

        Evidencia guardada = evidenciaDao.save(nueva);
        return enriquecerDto(guardada);
    }

    /**
     * Recibe un archivo binario real vía {@code multipart/form-data}, calcula su SHA-256 real sobre los bytes,
     * lo persiste en disco evitando Path Traversal y guarda sus metadatos en PostgreSQL.
     * En peticiones HTTP autenticadas, resuelve el autor real con {@link SecurityContextHelper}.
     *
     * @param archivo fichero adjunto recibido en la petición multipart.
     * @param hallazgoId identificador del hallazgo al que se vincula la evidencia.
     * @param remediacionId identificador opcional de la remediación asociada.
     * @param subidoPor identificador de respaldo utilizado únicamente si no hay sesión HTTP autenticada.
     * @return evidencia registrada con su ruta saneada y huella SHA-256.
     */
    public EvidenciaResponseDto subirEvidenciaMultipart(MultipartFile archivo,
                                                        Long hallazgoId,
                                                        Long remediacionId,
                                                        Long subidoPor) {
        if (archivo == null || archivo.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Debe adjuntar un archivo no vacio.");
        }

        subidoPor = SecurityContextHelper.resolveAuthenticatedUserId(usuarioDao, subidoPor);
        validarIntegridadReferencial(hallazgoId, remediacionId, subidoPor);

        String nombreLimpio = sanearNombreFichero(archivo.getOriginalFilename());
        String tipoMime = (archivo.getContentType() != null && !archivo.getContentType().isBlank())
                ? archivo.getContentType().trim()
                : "application/octet-stream";
        if (tipoMime.length() > 100) {
            tipoMime = tipoMime.substring(0, 100);
        }

        byte[] bytes;
        try {
            bytes = archivo.getBytes();
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "No se pudieron leer los bytes del archivo adjunto.", e);
        }

        String hashSha256 = calcularSha256(bytes);
        if (!PATRON_SHA256.matcher(hashSha256).matches()) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "El hash SHA-256 calculado no cumple el patron hexadecimal requerido.");
        }

        String rutaGuardada = guardarArchivoEnDisco(bytes, nombreLimpio);

        Evidencia nueva = new Evidencia(
                hallazgoId,
                remediacionId,
                nombreLimpio,
                hashSha256,
                tipoMime,
                rutaGuardada,
                (long) bytes.length,
                subidoPor
        );

        Evidencia guardada = evidenciaDao.save(nueva);
        return enriquecerDto(guardada);
    }

    /**
     * Calcula el resumen criptográfico SHA-256 de un arreglo de bytes
     * devolviendo exactamente 64 caracteres hexadecimales en minúscula.
     *
     * @param datos arreglo de bytes sobre el que calcular la huella.
     * @return cadena hexadecimal SHA-256 de 64 caracteres.
     */
    public String calcularSha256(byte[] datos) {
        if (datos == null) {
            throw new IllegalArgumentException("Los datos para calcular SHA-256 no pueden ser nulos.");
        }
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashBytes = digest.digest(datos);
            return HexFormat.of().formatHex(hashBytes);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Algoritmo SHA-256 no disponible en la JVM.", e);
        }
    }

    //Valida claves foraneas (hallazgo obligatorio, remediacion coherente y usuario opcional)
    private void validarIntegridadReferencial(Long hallazgoId, Long remediacionId, Long subidoPor) {
        if (hallazgoId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El campo 'hallazgoId' es obligatorio.");
        }
        hallazgoDao.findById(hallazgoId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "El hallazgo con ID " + hallazgoId + " no existe."));

        if (remediacionId != null) {
            Remediacion rem = remediacionDao.findById(remediacionId).orElseThrow(() ->
                    new ResponseStatusException(HttpStatus.NOT_FOUND,
                            "La remediacion con ID " + remediacionId + " no existe."));
            if (!hallazgoId.equals(rem.getHallazgoId())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "La remediacion con ID " + remediacionId + " pertenece al hallazgo " + rem.getHallazgoId() +
                                ", no al hallazgo " + hallazgoId + ".");
            }
        }

        if (subidoPor != null) {
            usuarioDao.findById(subidoPor).orElseThrow(() ->
                    new ResponseStatusException(HttpStatus.NOT_FOUND,
                            "El usuario con ID " + subidoPor + " no existe."));
        }
    }

    //Sanea nombres de archivo eliminando rutas relativas y caracteres peligrosos (prevencion Path Traversal)
    private String sanearNombreFichero(String nombreOriginal) {
        if (nombreOriginal == null || nombreOriginal.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El nombre del fichero es obligatorio.");
        }
        Path fileName = Paths.get(nombreOriginal.trim()).getFileName();
        if (fileName == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Nombre de fichero no valido.");
        }
        String saneado = fileName.toString().replaceAll("[^a-zA-Z0-9._-]", "_");
        if (saneado.isBlank() || ".".equals(saneado) || "..".equals(saneado)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Nombre de fichero no valido tras saneamiento.");
        }
        return saneado.length() > 255 ? saneado.substring(saneado.length() - 255) : saneado;
    }

    private String construirRutaLogica(String rutaOpcional, String nombreLimpio) {
        if (rutaOpcional != null && !rutaOpcional.isBlank()) {
            String rutaLimpia = rutaOpcional.trim();
            if (rutaLimpia.contains("..")) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "La ruta de almacenamiento no puede contener secuencias '..'.");
            }
            return rutaLimpia.length() > 500 ? rutaLimpia.substring(0, 500) : rutaLimpia;
        }
        LocalDate hoy = LocalDate.now();
        String mes = String.format("%02d", hoy.getMonthValue());
        String rutaPorDefecto = "/var/vulnfollowup/evidencias/" + hoy.getYear() + "/" + mes + "/" + nombreLimpio;
        return rutaPorDefecto.length() > 500 ? rutaPorDefecto.substring(0, 500) : rutaPorDefecto;
    }

    private String guardarArchivoEnDisco(byte[] bytes, String nombreLimpio) {
        LocalDate hoy = LocalDate.now();
        String anio = String.valueOf(hoy.getYear());
        String mes = String.format("%02d", hoy.getMonthValue());
        Path directorioBase = Paths.get("uploads", "evidencias", anio, mes).toAbsolutePath().normalize();
        String nombreUnico = UUID.randomUUID() + "_" + nombreLimpio;
        Path destino = directorioBase.resolve(nombreUnico).normalize();

        if (!destino.startsWith(directorioBase)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ruta de destino no permitida.");
        }

        try {
            Files.createDirectories(directorioBase);
            Files.write(destino, bytes);
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Error al almacenar el archivo fisico de evidencia.", e);
        }

        String rutaRelativa = "uploads/evidencias/" + anio + "/" + mes + "/" + nombreUnico;
        return rutaRelativa.length() > 500 ? rutaRelativa.substring(0, 500) : rutaRelativa;
    }

    private EvidenciaResponseDto enriquecerDto(Evidencia ev) {
        String subidoPorNombre = null;
        if (ev.getSubidoPor() != null) {
            subidoPorNombre = usuarioDao.findById(ev.getSubidoPor())
                    .map(Usuario::getNombreUsuario)
                    .orElse("Usuario #" + ev.getSubidoPor());
        }
        return EvidenciaResponseDto.fromEntityEnriched(ev, subidoPorNombre);
    }
}
