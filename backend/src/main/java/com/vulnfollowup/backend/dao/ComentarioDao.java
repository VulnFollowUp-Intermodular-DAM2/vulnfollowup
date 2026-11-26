package com.vulnfollowup.backend.dao;

//Contrato DAO para la entidad Comentario sobre JDBC puro
import com.vulnfollowup.backend.modelo.Comentario;

import java.util.List;
import java.util.Optional;

public interface ComentarioDao {

    //Obtiene el listado completo de comentarios tecnicos registrados
    List<Comentario> findAll();

    //Busca un comentario concreto por su identificador primario (ID)
    Optional<Comentario> findById(Long id);

    //Obtiene el historial cronologico de comentarios asociados a un hallazgo
    List<Comentario> findByHallazgoId(Long hallazgoId);

    //Persiste un comentario nuevo (INSERT) o actualiza su contenido (UPDATE)
    Comentario save(Comentario comentario);
}
