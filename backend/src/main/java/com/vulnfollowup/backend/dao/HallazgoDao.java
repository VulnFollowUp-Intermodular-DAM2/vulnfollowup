package com.vulnfollowup.backend.dao;

//Import que nos extrae lo que necesitamos de hallazgo sin tener que definirlo
//nuevamente en esta interfaz
import com.vulnfollowup.backend.modelo.Hallazgo;

import java.util.List;
import java.util.Optional;

public interface HallazgoDao {

    //Obtiene la lista completa de hallazgos registrados en la base de datos
    List<Hallazgo> findAll();

    //Busca un hallazgo por su identificador primario autoincremental (ID)
    Optional<Hallazgo> findById(Long id);

    //Obtiene todos los hallazgos asociados a un activo concreto
    List<Hallazgo> findByActivoId(Long activoId);

    //Busca si ya existe un hallazgo registrado para la pareja unica (activoId, vulnerabilidadId)
    Optional<Hallazgo> findByActivoIdAndVulnerabilidadId(Long activoId, Long vulnerabilidadId);

    //Persiste un nuevo hallazgo (INSERT) o actualiza su estado (UPDATE)
    Hallazgo save(Hallazgo hallazgo);
}

