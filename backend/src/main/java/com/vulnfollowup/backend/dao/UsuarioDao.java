package com.vulnfollowup.backend.dao;

//Import que nos extrae lo que necesitamos de usuario sin tener que definirlo
//nuevamente en esta interfaz
import com.vulnfollowup.backend.modelo.Usuario;

import java.util.Optional;

public interface UsuarioDao {

    //Busca usuario y su rol en PostgreSQL a partir del mail
    Optional<Usuario> findByEmail(String email);

    //Busca usuario y su rol en PostgreSQL a partir de su identificador primario
    Optional<Usuario> findById(Long id);

}
