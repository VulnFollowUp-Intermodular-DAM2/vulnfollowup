package com.vulnfollowup.backend.dto;

import com.vulnfollowup.backend.modelo.Activo;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.OffsetDateTime;

/**
 * Objeto de Transferencia de Datos (DTO) inmutable para la entidad {@link Activo}.
 * Desacopla la representación expuesta en la API REST del modelo de base de datos.
 *
 * @param id               identificador único del activo en PostgreSQL.
 * @param nombre           nombre descriptivo del activo tecnológico.
 * @param codigoInventario código único corporativo de inventario.
 * @param tipoActivo       categoría técnica ({@code SERVIDOR}, {@code BASE_DATOS}, {@code APLICACION_WEB}, etc.).
 * @param direccionIp      dirección IP literal IPv4/IPv6 almacenada como {@code INET} en base de datos.
 * @param fqdn             nombre de dominio completo (FQDN) asociado al activo.
 * @param ubicacion        ubicación física o lógica en la infraestructura.
 * @param criticidad       nivel de criticidad ({@code BAJA}, {@code MEDIA}, {@code ALTA}, {@code CRITICA}).
 * @param responsableId    identificador del usuario responsable asignado al activo.
 * @param proveedorId      identificador del proveedor TIC externo vinculado, si aplica.
 * @param contratoId       identificador del contrato SLA asociado al proveedor del activo.
 * @param activo           indicador de disponibilidad lógica del registro ({@code true} por defecto).
 * @param creadoEn         marca temporal UTC de creación del registro.
 * @param actualizadoEn    marca temporal UTC de última modificación del registro.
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

    /**
     * Constructor compacto de normalización que asigna {@code true} a {@code activo}
     * cuando el cliente omite este campo o lo envía como {@code null} en la petición JSON.
     */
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
