package com.vulnfollowup.backend.dao;

//Contrato DAO para la entidad Contrato (SGE / DORA) sobre JDBC puro
import com.vulnfollowup.backend.modelo.Contrato;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ContratoDao {

    //Obtiene el listado completo de contratos ordenados por ID
    List<Contrato> findAll();

    //Busca un contrato por su identificador primario (ID)
    Optional<Contrato> findById(Integer id);

    //Busca un contrato por su codigo unico de referencia (insensible a mayusculas)
    Optional<Contrato> findByCodigoReferencia(String codigoReferencia);

    //Obtiene todos los contratos vinculados a un proveedor TIC concreto
    List<Contrato> findByProveedorId(Integer proveedorId);

    //Devuelve los contratos activos cuya fecha_fin es estrictamente anterior a fechaCorte (regla DORA)
    List<Contrato> findVencidos(LocalDate fechaCorte);

    //Devuelve los contratos activos cuya fecha_fin vence en el intervalo [desde, hasta]
    List<Contrato> findProximosAVencer(LocalDate desde, LocalDate hasta);

    //Persiste un nuevo contrato (INSERT) o actualiza uno existente (UPDATE)
    Contrato save(Contrato contrato);

    //Desactiva logicamente un contrato estableciendo activo = FALSE
    boolean desactivar(Integer id);
}
