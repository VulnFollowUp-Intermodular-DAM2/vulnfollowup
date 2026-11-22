package com.vulnfollowup.backend.servicio;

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

    //Lista todos los comentarios registrados enriquecidos con el nombre del autor
    public List<ComentarioDto> findAll() {
        return comentarioDao.findAll().stream()
                .map(this::enriquecerDto)
                .toList();
    }

    //Busca un comentario por su ID
    public Optional<ComentarioDto> findById(Long id) {
        return comentarioDao.findById(id)
                .map(this::enriquecerDto);
    }

    //Recupera los comentarios de un hallazgo verificando primero que el hallazgo exista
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

    //Registra un nuevo comentario tecnico validando hallazgo, autor opcional y contenido no vacio
    public ComentarioDto crearComentario(ComentarioDto dto) {
        if (dto == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Los datos del comentario son obligatorios.");
        }
        if (dto.getHallazgoId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El campo 'hallazgoId' es obligatorio.");
        }
        if (dto.getContenido() == null || dto.getContenido().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El contenido del comentario es obligatorio.");
        }

        hallazgoDao.findById(dto.getHallazgoId()).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "El hallazgo con ID " + dto.getHallazgoId() + " no existe."));

        String autorNombre = null;
        if (dto.getUsuarioId() != null) {
            Usuario usuario = usuarioDao.findById(dto.getUsuarioId()).orElseThrow(() ->
                    new ResponseStatusException(HttpStatus.NOT_FOUND,
                            "El usuario autor con ID " + dto.getUsuarioId() + " no existe."));
            autorNombre = usuario.getNombreUsuario();
        }

        Comentario nuevo = new Comentario(dto.getHallazgoId(), dto.getUsuarioId(), dto.getContenido().trim());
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
