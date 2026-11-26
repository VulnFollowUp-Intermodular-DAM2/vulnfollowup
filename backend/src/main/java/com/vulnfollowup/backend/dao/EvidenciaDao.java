package com.vulnfollowup.backend.dao;

//Contrato DAO para la entidad Evidencia sobre JDBC puro
import com.vulnfollowup.backend.modelo.Evidencia;

import java.util.List;
import java.util.Optional;

public interface EvidenciaDao {

    //Obtiene todas las evidencias registradas ordenadas por ID
    List<Evidencia> findAll();

    //Busca una evidencia por su clave primaria autoincremental (ID)
    Optional<Evidencia> findById(Long id);

    //Obtiene todas las evidencias adjuntas a un hallazgo concreto
    List<Evidencia> findByHallazgoId(Long hallazgoId);

    //Obtiene todas las evidencias vinculadas a una remediacion concreta
    List<Evidencia> findByRemediacionId(Long remediacionId);

    //Persiste una nueva evidencia (INSERT) o actualiza sus metadatos (UPDATE)
    Evidencia save(Evidencia evidencia);
}
