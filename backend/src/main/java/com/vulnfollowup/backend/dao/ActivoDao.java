package com.vulnfollowup.backend.dao;

import com.vulnfollowup.backend.modelo.Activo;

import java.util.List;
import java.util.Optional;

public interface ActivoDao {

    List<Activo> findAll();

    Optional<Activo> findById(Long id);

    Optional<Activo> findByCodigoInventario(String codigoInventario);

    List<Activo> findByCriticidad(String criticidad);

    Activo save(Activo activo);
}
