package com.vulnfollowup.backend.dao;

import com.vulnfollowup.backend.modelo.Proveedor;

import java.util.List;
import java.util.Optional;

/**
 * Contrato DAO para la entidad {@link Proveedor} (proveedores TIC / DORA) sobre JDBC puro ({@code ADR-004}).
 */
public interface ProveedorDao {

    /**
     * Obtiene el listado completo de proveedores TIC registrados en PostgreSQL.
     *
     * @return lista completa de proveedores.
     */
    List<Proveedor> findAll();

    /**
     * Busca un proveedor concreto a partir de su identificador primario.
     *
     * @param id identificador del proveedor.
     * @return {@link Optional} con el proveedor encontrado, o vacío si no existe.
     */
    Optional<Proveedor> findById(Integer id);

    /**
     * Busca un proveedor por su nombre comercial (insensible a mayúsculas).
     *
     * @param nombre nombre comercial del proveedor TIC.
     * @return {@link Optional} con el proveedor coincidente, o vacío si no existe.
     */
    Optional<Proveedor> findByNombre(String nombre);

    /**
     * Busca un proveedor por su código fiscal único (CIF / NIF).
     *
     * @param cifNif identificador fiscal del proveedor.
     * @return {@link Optional} con el proveedor coincidente, o vacío si no existe.
     */
    Optional<Proveedor> findByCifNif(String cifNif);

    /**
     * Guarda un proveedor nuevo ({@code INSERT}) o actualiza uno existente ({@code UPDATE}).
     *
     * @param proveedor entidad de proveedor a persistir.
     * @return proveedor persistido con ID y marcas temporales actualizadas.
     */
    Proveedor save(Proveedor proveedor);

    /**
     * Desactiva lógicamente un proveedor estableciendo {@code activo = FALSE}.
     *
     * @param id identificador del proveedor a desactivar.
     * @return {@code true} si existía el registro y se actualizó.
     */
    boolean desactivar(Integer id);
}
