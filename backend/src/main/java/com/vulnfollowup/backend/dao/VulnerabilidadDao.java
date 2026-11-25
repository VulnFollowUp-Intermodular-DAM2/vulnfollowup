package com.vulnfollowup.backend.dao;

//Import que nos extrae lo que necesitamos de vulnerabilidad sin tener que definirlo
//nuevamente en esta interfaz
import com.vulnfollowup.backend.modelo.Vulnerabilidad;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface VulnerabilidadDao {

    //Obtiene el catalogo completo de vulnerabilidades registradas en PostgreSQL
    List<Vulnerabilidad> findAll();

    //Busca una vulnerabilidad por su identificador primario autoincremental (ID)
    Optional<Vulnerabilidad> findById(Long id);

    //Busca una vulnerabilidad por su codigo normalizado CVE (ej. CVE-2024-3094)
    Optional<Vulnerabilidad> findByCve(String cve);

    //Guarda una nueva vulnerabilidad (INSERT) o actualiza una existente (UPDATE)
    Vulnerabilidad save(Vulnerabilidad vulnerabilidad);

    //Inserta o actualiza por cve_id usando una Connection transaccional compartida (No cierra 'conn'
    Vulnerabilidad upsert(Vulnerabilidad vulnerabilidad, Connection conn) throws SQLException;

}

