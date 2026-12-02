package com.vulnfollowup.backend.dao;

//Import que nos extrae lo que necesitamos de proveedor sin tener que definirlo
//nuevamente en esta interfaz
import com.vulnfollowup.backend.modelo.Proveedor;

import java.util.List;
import java.util.Optional;

public interface ProveedorDao {

    //Obtiene el listado completo de proveedores TIC registrados en PostgreSQL
    List<Proveedor> findAll();

    //Busca un proveedor concreto a partir de su identificador primario (ID)
    Optional<Proveedor> findById(Integer id);

    //Busca un proveedor por su nombre comercial (insensible a mayusculas)
    Optional<Proveedor> findByNombre(String nombre);

    //Busca un proveedor por su codigo fiscal unico (CIF / NIF)
    Optional<Proveedor> findByCifNif(String cifNif);

    //Guarda un proveedor nuevo (INSERT) o actualiza uno existente (UPDATE)
    Proveedor save(Proveedor proveedor);

    //Desactiva logicamente un proveedor estableciendo activo = FALSE
    boolean desactivar(Integer id);
}
