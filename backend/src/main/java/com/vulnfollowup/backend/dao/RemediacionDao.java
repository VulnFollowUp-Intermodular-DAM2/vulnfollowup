package com.vulnfollowup.backend.dao;

//Contrato DAO para la entidad Remediacion sobre JDBC puro
import com.vulnfollowup.backend.modelo.Remediacion;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface RemediacionDao {

    //Obtiene todas las remediaciones registradas ordenadas por ID
    List<Remediacion> findAll();

    //Busca una remediacion por su clave primaria autoincremental (ID)
    Optional<Remediacion> findById(Long id);

    //Busca una remediacion por ID reutilizando una conexion transaccional gestionada por el servicio
    Optional<Remediacion> findById(Connection conn, Long id) throws SQLException;

    //Obtiene todas las remediaciones asociadas a un hallazgo concreto
    List<Remediacion> findByHallazgoId(Long hallazgoId);

    //Persiste una nueva remediacion (INSERT) o actualiza sus datos y verificacion (UPDATE)
    Remediacion save(Remediacion remediacion);

    //Persiste o actualiza una remediacion dentro de una transaccion JDBC existente
    Remediacion save(Connection conn, Remediacion remediacion) throws SQLException;
}
