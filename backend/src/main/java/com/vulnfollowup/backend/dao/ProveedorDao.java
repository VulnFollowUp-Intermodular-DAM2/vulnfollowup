package com.vulnfollowup.backend.dao;

import com.vulnfollowup.backend.modelo.Proveedor;

import java.util.List;
import java.util.Optional;

public interface ProveedorDao {

    List<Proveedor> findAll();

    Optional<Proveedor> findById(Integer id);

    Optional<Proveedor> findByCifNif(String cifNif);

    Proveedor save(Proveedor proveedor);
}
