package com.vulnfollowup.backend.dao;

//Import que nos extrae lo que necesitamos de hallazgo sin tener que definirlo
//nuevamente en esta interfaz
import com.vulnfollowup.backend.modelo.Hallazgo;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface HallazgoDao {

    //Obtiene la lista completa de hallazgos registrados en la base de datos
    List<Hallazgo> findAll();

    //Busca un hallazgo por su identificador primario autoincremental (ID)
    Optional<Hallazgo> findById(Long id);

    //Busca un hallazgo por ID reutilizando una conexion transaccional gestionada por el servicio
    Optional<Hallazgo> findById(Connection conn, Long id) throws SQLException;

    //Obtiene todos los hallazgos asociados a un activo concreto
    List<Hallazgo> findByActivoId(Long activoId);

    //Filtra todos los hallazgos que se encuentran en un estado determinado (ej. ABIERTO, EN_REMEDIACION)
    List<Hallazgo> findByEstado(String estado);

    //Busca si ya existe un hallazgo registrado para la pareja unica (activoId, vulnerabilidadId)
    Optional<Hallazgo> findByActivoIdAndVulnerabilidadId(Long activoId, Long vulnerabilidadId);

    //Persiste un nuevo hallazgo (INSERT) o actualiza su estado (UPDATE)
    Hallazgo save(Hallazgo hallazgo);

    //Persiste o actualiza un hallazgo reutilizando una conexion transaccional gestionada por el servicio
    Hallazgo save(Connection conn, Hallazgo hallazgo) throws SQLException;

    //Actualiza unicamente el estado de un hallazgo dentro de una transaccion JDBC existente
    boolean actualizarEstado(Connection conn, Long hallazgoId, String nuevoEstado) throws SQLException;
}

