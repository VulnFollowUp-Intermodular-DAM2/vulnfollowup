package com.vulnfollowup.backend.dto;

import com.vulnfollowup.backend.modelo.Proveedor;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.OffsetDateTime;

/**
 * Objeto de Transferencia de Datos (DTO) inmutable para la entidad {@link Proveedor}.
 * Utilizado para recibir y responder peticiones de proveedores TIC sin exponer detalles internos.
 *
 * @param id               identificador único del proveedor TIC en PostgreSQL.
 * @param nombre           razón social o denominación comercial única del proveedor.
 * @param cifNif           identificador fiscal (CIF/NIF) único del proveedor normalizado en mayúsculas.
 * @param emailContacto    correo electrónico de contacto del proveedor validado frente a formato estándar.
 * @param telefonoContacto teléfono de contacto operativo o de incidencias del proveedor.
 * @param criticidad       clasificación de riesgo DORA ({@code BAJA}, {@code MEDIA}, {@code ALTA}, {@code CRITICA}).
 * @param activo           indica si el proveedor continúa activo ({@code true} por defecto).
 * @param creadoEn         marca temporal UTC de alta del registro.
 * @param actualizadoEn    marca temporal UTC de última modificación del registro.
 */
public record ProveedorDto(
        Integer id,

        @NotBlank(message = "El nombre del proveedor es obligatorio")
        @Size(max = 100, message = "El nombre del proveedor no puede superar los 100 caracteres")
        String nombre,

        @NotBlank(message = "El CIF/NIF del proveedor es obligatorio")
        @Size(max = 20, message = "El CIF/NIF no puede superar los 20 caracteres")
        String cifNif,

        @Email(message = "El formato del correo electronico no es valido")
        @Size(max = 120, message = "El correo de contacto no puede superar los 120 caracteres")
        String emailContacto,

        @Size(max = 25, message = "El telefono de contacto no puede superar los 25 caracteres")
        String telefonoContacto,

        String criticidad,
        Boolean activo,
        OffsetDateTime creadoEn,
        OffsetDateTime actualizadoEn
) {

    /**
     * Constructor compacto de normalización que asigna {@code true} a {@code activo}
     * cuando el cliente omite este campo o lo envía como {@code null} en la petición JSON.
     */
    public ProveedorDto {
        if (activo == null) {
            activo = true;
        }
    }

    /**
     * Convierte una entidad de dominio {@link Proveedor} a su DTO correspondiente.
     *
     * @param p entidad {@link Proveedor} recuperada desde la capa DAO, o {@code null}.
     * @return DTO equivalente para respuestas REST, o {@code null} si {@code p} es nulo.
     */
    public static ProveedorDto fromEntity(Proveedor p) {
        if (p == null) {
            return null;
        }
        return new ProveedorDto(
                p.getId(),
                p.getNombre(),
                p.getCifNif(),
                p.getEmailContacto(),
                p.getTelefonoContacto(),
                p.getCriticidad(),
                p.isActivo(),
                p.getCreadoEn(),
                p.getActualizadoEn()
        );
    }

    /**
     * Transforma este DTO en una entidad {@link Proveedor} lista para su persistencia en base de datos.
     *
     * @return entidad de dominio {@link Proveedor} con los campos mapeados desde este registro.
     */
    public Proveedor toEntity() {
        Proveedor p = new Proveedor();
        p.setId(this.id);
        p.setNombre(this.nombre);
        p.setCifNif(this.cifNif);
        p.setEmailContacto(this.emailContacto);
        p.setTelefonoContacto(this.telefonoContacto);
        p.setCriticidad(this.criticidad);
        p.setActivo(Boolean.TRUE.equals(this.activo));
        p.setCreadoEn(this.creadoEn);
        p.setActualizadoEn(this.actualizadoEn);
        return p;
    }
}
