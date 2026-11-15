package com.vulnfollowup.backend.servicio;

import com.vulnfollowup.backend.dao.VulnerabilidadDao;
import com.vulnfollowup.backend.dto.VulnerabilidadDto;
import com.vulnfollowup.backend.modelo.Vulnerabilidad;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Servicio de negocio para el catalogo de vulnerabilidades y puntuaciones CVSS.
 * Aplica validaciones de reglas de negocio (rangos CVSS, severidad permitida,
 * unicidad de codigo CVE) y traduce entre DTOs y entidades de persistencia.
 */
@Service
public class VulnerabilidadService {

    //Conjunto de severidades validas segun la restriccion CHECK de PostgreSQL (V003)
    private static final Set<String> SEVERIDADES_VALIDAS = Set.of(
            "INFORMATIVA", "BAJA", "MEDIA", "ALTA", "CRITICA"
    );

    private final VulnerabilidadDao vulnerabilidadDao;

    //Inyeccion de dependencias por constructor del DAO de vulnerabilidades
    public VulnerabilidadService(VulnerabilidadDao vulnerabilidadDao) {
        this.vulnerabilidadDao = vulnerabilidadDao;
    }

    //Obtiene todas las vulnerabilidades registradas y las transforma a DTOs
    public List<VulnerabilidadDto> findAll() {
        return vulnerabilidadDao.findAll().stream()
                .map(VulnerabilidadDto::fromEntity)
                .toList();
    }

    //Busca una vulnerabilidad por su ID numerico
    public Optional<VulnerabilidadDto> findById(Long id) {
        return vulnerabilidadDao.findById(id)
                .map(VulnerabilidadDto::fromEntity);
    }

    //Busca una vulnerabilidad por su identificador CVE
    public Optional<VulnerabilidadDto> findByCve(String cve) {
        return vulnerabilidadDao.findByCve(cve)
                .map(VulnerabilidadDto::fromEntity);
    }

    //Crea y persiste una nueva vulnerabilidad aplicando validaciones de dominio
    public VulnerabilidadDto crearVulnerabilidad(VulnerabilidadDto dto) {
        if (dto == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Los datos de la vulnerabilidad no pueden ser nulos.");
        }

        //Validacion de campos obligatorios
        if (dto.getCveId() == null || dto.getCveId().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El identificador CVE es obligatorio.");
        }
        if (dto.getTitulo() == null || dto.getTitulo().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El titulo de la vulnerabilidad es obligatorio.");
        }
        if (dto.getDescripcion() == null || dto.getDescripcion().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La descripcion técnica es obligatoria.");
        }
        if (dto.getPuntuacionCvss() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La puntuacion CVSS es obligatoria.");
        }

        //Validacion del rango de puntuacion CVSS (0.0 a 10.0)
        if (dto.getPuntuacionCvss() < 0.0 || dto.getPuntuacionCvss() > 10.0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "La puntuacion CVSS debe estar comprendida estrictamente entre 0.0 y 10.0 (recibido: " + dto.getPuntuacionCvss() + ").");
        }

        //Validacion de severidad admitida
        if (dto.getSeveridad() == null || !SEVERIDADES_VALIDAS.contains(dto.getSeveridad().trim().toUpperCase())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "La severidad debe ser una de las siguientes: INFORMATIVA, BAJA, MEDIA, ALTA, CRITICA.");
        }

        //Comprobacion de unicidad del codigo CVE (evita colisiones y devuelve 409 Conflict)
        String cveNormalizado = dto.getCveId().trim().toUpperCase();
        if (vulnerabilidadDao.findByCve(cveNormalizado).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Ya existe una vulnerabilidad registrada con el codigo CVE: " + cveNormalizado);
        }

        //Mapeo a entidad y persistencia en PostgreSQL mediante el DAO
        Vulnerabilidad entidad = dto.toEntity();
        entidad.setCveId(cveNormalizado);
        entidad.setSeveridad(dto.getSeveridad().trim().toUpperCase());

        Vulnerabilidad guardada = vulnerabilidadDao.save(entidad);
        return VulnerabilidadDto.fromEntity(guardada);
    }
}

