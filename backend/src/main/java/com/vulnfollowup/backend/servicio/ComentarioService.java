package com.vulnfollowup.backend.servicio;

import com.vulnfollowup.backend.config.SecurityContextHelper;
import com.vulnfollowup.backend.dao.ComentarioDao;
import com.vulnfollowup.backend.dao.HallazgoDao;
import com.vulnfollowup.backend.dao.UsuarioDao;
import com.vulnfollowup.backend.dto.ComentarioDto;
import com.vulnfollowup.backend.modelo.Comentario;
import com.vulnfollowup.backend.modelo.Usuario;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

/**
 * Servicio de negocio para el historial de comentarios tecnicos asociados a hallazgos.
 * Valida integridad referencial con hallazgos y usuarios y enriquece las respuestas con el autor.
 */
@Service
public class ComentarioService {

    private final ComentarioDao comentarioDao;
    private final HallazgoDao hallazgoDao;
    private final UsuarioDao usuarioDao;

    public ComentarioService(ComentarioDao comentarioDao, HallazgoDao hallazgoDao, UsuarioDao usuarioDao) {
        this.comentarioDao = comentarioDao;
        this.hallazgoDao = hallazgoDao;
        this.usuarioDao = usuarioDao;
    }

    /**
     * Lista todos los comentarios registrados enriquecidos con el nombre de usuario de cada autor.
     *
     * @return lista completa de {@link ComentarioDto}.
     */
    public List<ComentarioDto> findAll() {
        return comentarioDao.findAll().stream()
                .map(this::enriquecerDto)
                .toList();
    }

    /**
     * Busca un comentario concreto por su clave primaria enriqueciendo el nombre del autor.
     *
     * @param id identificador del comentario.
     * @return {@link Optional} con el {@link ComentarioDto} encontrado, o vacío si no existe.
     */
    public Optional<ComentarioDto> findById(Long id) {
        return comentarioDao.findById(id)
                .map(this::enriquecerDto);
    }

    /**
     * Recupera los comentarios de un hallazgo ordenados cronológicamente, comprobando antes que el hallazgo exista.
     *
     * @param hallazgoId identificador del hallazgo consultado.
     * @return lista de {@link ComentarioDto} asociados al hallazgo.
     * @throws ResponseStatusException {@code 400 Bad Request} si {@code hallazgoId} es nulo o {@code 404 Not Found} si el hallazgo no existe.
     */
    public List<ComentarioDto> findByHallazgoId(Long hallazgoId) {
        if (hallazgoId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El ID del hallazgo no puede ser nulo.");
        }
        hallazgoDao.findById(hallazgoId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "El hallazgo con ID " + hallazgoId + " no existe."));

        return comentarioDao.findByHallazgoId(hallazgoId).stream()
                .map(this::enriquecerDto)
                .toList();
    }

    /**
     * Registra un nuevo comentario técnico validando el hallazgo asociado y contenido no vacío.
     * En peticiones HTTP autenticadas, {@link SecurityContextHelper} impone el identificador real
     * del usuario autenticado ignorando {@code dto.usuarioId()} para evitar suplantaciones.
     *
     * @param dto datos del comentario técnico a crear.
     * @return comentario persistido y enriquecido con el nombre de usuario del autor.
     */
    public ComentarioDto crearComentario(ComentarioDto dto) {
        if (dto == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Los datos del comentario son obligatorios.");
        }
        if (dto.hallazgoId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El campo 'hallazgoId' es obligatorio.");
        }
        if (dto.contenido() == null || dto.contenido().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El contenido del comentario es obligatorio.");
        }

        hallazgoDao.findById(dto.hallazgoId()).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "El hallazgo con ID " + dto.hallazgoId() + " no existe."));

        Long usuarioId = SecurityContextHelper.resolveAuthenticatedUserId(usuarioDao, dto.usuarioId());
        String autorNombre = null;
        if (usuarioId != null) {
            Usuario usuario = usuarioDao.findById(usuarioId).orElseThrow(() ->
                    new ResponseStatusException(HttpStatus.NOT_FOUND,
                            "El usuario autor con ID " + usuarioId + " no existe."));
            autorNombre = usuario.getNombreUsuario();
        }

        Comentario nuevo = new Comentario(dto.hallazgoId(), usuarioId, dto.contenido().trim());
        Comentario guardado = comentarioDao.save(nuevo);
        return ComentarioDto.fromEntityEnriched(guardado, autorNombre);
    }

    //metodo auxiliar para enriquecer un Comentario con el nombre de usuario de su autor
    private ComentarioDto enriquecerDto(Comentario c) {
        String autorNombre = null;
        if (c.getUsuarioId() != null) {
            autorNombre = usuarioDao.findById(c.getUsuarioId())
                    .map(Usuario::getNombreUsuario)
                    .orElse("Usuario #" + c.getUsuarioId());
        }
        return ComentarioDto.fromEntityEnriched(c, autorNombre);
    }
}
