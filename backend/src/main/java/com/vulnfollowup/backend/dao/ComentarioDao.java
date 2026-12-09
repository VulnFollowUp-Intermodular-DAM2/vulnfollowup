package com.vulnfollowup.backend.dao;

import com.vulnfollowup.backend.modelo.Comentario;

import java.util.List;
import java.util.Optional;

/**
 * Contrato DAO para la entidad {@link Comentario} sobre JDBC puro ({@code ADR-004}).
 * Gestiona las notas técnicas asociadas al seguimiento de hallazgos de seguridad.
 */
public interface ComentarioDao {

    /**
     * Obtiene el listado completo de comentarios técnicos registrados.
     *
     * @return listado completo de comentarios.
     */
    List<Comentario> findAll();

    /**
     * Busca un comentario concreto por su identificador primario.
     *
     * @param id identificador del comentario.
     * @return {@link Optional} con el comentario encontrado, o vacío si no existe.
     */
    Optional<Comentario> findById(Long id);

    /**
     * Obtiene el historial cronológico de comentarios asociados a un hallazgo.
     *
     * @param hallazgoId identificador del hallazgo padre.
     * @return lista ordenada de comentarios vinculados al hallazgo.
     */
    List<Comentario> findByHallazgoId(Long hallazgoId);

    /**
     * Persiste un comentario nuevo ({@code INSERT}) o actualiza su contenido ({@code UPDATE}).
     *
     * @param comentario entidad de comentario a guardar.
     * @return comentario persistido con su identificador asignado.
     */
    Comentario save(Comentario comentario);
}
