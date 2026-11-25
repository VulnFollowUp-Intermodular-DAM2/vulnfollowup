package com.vulnfollowup.backend.dto;

import com.vulnfollowup.backend.modelo.Usuario;

public record UsuarioResponseDto(
    Long id,
    String nombreUsuario,
    String email,
    boolean activo,
    String rol
) {

    //Metodo factoria para convertir modelo Usuario de la BD a un DTO seguro

    public static UsuarioResponseDto desdeModelo(Usuario usuario){
        return new UsuarioResponseDto(
            usuario.getId(),
            usuario.getNombreUsuario(),
            usuario.getEmail(),
            usuario.isActivo(),
            usuario.getRol()
        );


    }

}
