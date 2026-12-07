package com.vulnfollowup.backend.dto;

import com.vulnfollowup.backend.modelo.Activo;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.OffsetDateTime;

/**
 * Objeto de Transferencia de Datos (DTO) inmutable para la entidad Activo.
 * Desacopla la representacion expuesta en la API REST del modelo de base de datos.
 */
public record ActivoDto(
        Long id,

        @NotBlank(message = "El nombre del activo es obligatorio")
        @Size(max = 100, message = "El nombre del activo no puede superar los 100 caracteres")
        String nombre,

        @Size(max = 50, message = "El codigo de inventario no puede superar los 50 caracteres")
        String codigoInventario,

        @NotBlank(message = "El tipo de activo es obligatorio")
        @Size(max = 30, message = "El tipo de activo no puede superar los 30 caracteres")
        String tipoActivo,

        String direccionIp,

        @Size(max = 255, message = "El FQDN no puede superar los 255 caracteres")
        String fqdn,

        @Size(max = 100, message = "La ubicacion no puede superar los 100 caracteres")
        String ubicacion,

        String criticidad,
        Long responsableId,
        Integer proveedorId,
        Integer contratoId,
        Boolean activo,
        OffsetDateTime creadoEn,
        OffsetDateTime actualizadoEn
) {

    //Constructor compacto para asegurar el valor por defecto activo = true cuando no viene informado en JSON
    public ActivoDto {
        if (activo == null) {
            activo = true;
        }
    }

    /**
     * Convierte una entidad de dominio {@link Activo} en su representación DTO de salida.
     *
     * @param activo entidad de dominio recuperada desde la capa DAO, o {@code null}.
     * @return DTO equivalente para la respuesta REST, o {@code null} si {@code activo} es nulo.
     */
    public static ActivoDto fromEntity(Activo activo) {
        if (activo == null) {
            return null;
        }
        return new ActivoDto(
                activo.getId(),
                activo.getNombre(),
                activo.getCodigoInventario(),
                activo.getTipoActivo(),
                activo.getDireccionIp(),
                activo.getFqdn(),
                activo.getUbicacion(),
                activo.getCriticidad(),
                activo.getResponsableId(),
                activo.getProveedorId(),
                activo.getContratoId(),
                activo.isActivo(),
                activo.getCreadoEn(),
                activo.getActualizadoEn()
        );
    }

    /**
     * Transforma este DTO en una instancia {@link Activo} lista para su persistencia en la capa DAO.
     *
     * @return entidad de dominio {@link Activo} con los atributos volcados desde este registro.
     */
    public Activo toEntity() {
        Activo a = new Activo();
        a.setId(this.id);
        a.setNombre(this.nombre);
        a.setCodigoInventario(this.codigoInventario);
        a.setTipoActivo(this.tipoActivo);
        a.setDireccionIp(this.direccionIp);
        a.setFqdn(this.fqdn);
        a.setUbicacion(this.ubicacion);
        a.setCriticidad(this.criticidad);
        a.setResponsableId(this.responsableId);
        a.setProveedorId(this.proveedorId);
        a.setContratoId(this.contratoId);
        a.setActivo(Boolean.TRUE.equals(this.activo));
        a.setCreadoEn(this.creadoEn);
        a.setActualizadoEn(this.actualizadoEn);
        return a;
    }
}
