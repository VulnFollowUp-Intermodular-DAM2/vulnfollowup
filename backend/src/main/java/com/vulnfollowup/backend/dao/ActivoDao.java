package com.vulnfollowup.backend.dao;

//Import que nos extrae lo que necesitamos de activo sin tener que definirlo
//nuevamente en esta interfaz
import com.vulnfollowup.backend.modelo.Activo;

import java.util.List;
import java.util.Optional;

public interface ActivoDao {

    //Obtiene la lista completa de activos protegidos registrados en PostgreSQL
    List<Activo> findAll();

    //Busca un activo por su clave primaria autoincremental (ID)
    Optional<Activo> findById(Long id);

    //Busca un activo por su codigo unico de inventario (ej. ACT-PAY-001)
    Optional<Activo> findByCodigoInventario(String codigoInventario);

    //Filtra activos por su nivel de impacto o criticidad (BAJA, MEDIA, ALTA, CRITICA)
    List<Activo> findByCriticidad(String criticidad);

    //Persiste un nuevo activo con INSERT o actualiza sus datos con UPDATE
    Activo save(Activo activo);

    //Desactiva logicamente un activo estableciendo activo = FALSE
    boolean desactivar(Long id);
}
