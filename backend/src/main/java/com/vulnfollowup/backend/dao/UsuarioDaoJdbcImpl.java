package com.vulnfollowup.backend.dao;

import com.vulnfollowup.backend.modelo.Usuario;
import org.slf4j.LoggerFactory;
import org.slf4j.Logger;
import org.springframework.stereotype.Repository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.Optional;

/**
 * Implementación JDBC pura de {@link UsuarioDao} conectada al pool HikariCP ({@code ADR-004}).
 * <p>
 * Consulta las tablas {@code usuarios}, {@code usuario_rol} y {@code roles} con
 * {@link PreparedStatement} para autenticar cuentas y resolver su rol RBAC ({@code ADR-002}).
 * </p>
 */
@Repository
public class UsuarioDaoJdbcImpl implements UsuarioDao {

    private static final Logger log = LoggerFactory.getLogger(UsuarioDaoJdbcImpl.class);

    private final DataSource dataSource;

    public UsuarioDaoJdbcImpl(DataSource dataSource) {
        this.dataSource = dataSource;
    }

//Consulta base compartida con roles para reutilizacion en busqueda por email o ID
    private static final String SQL_SELECT_BASE = """
            SELECT u.id, u.nombre_usuario, u.email, u.password_hash, u.activo,
                   u.creado_en, u.actualizado_en, r.nombre AS rol
            FROM usuarios u
            LEFT JOIN usuario_rol ur ON u.id = ur.usuario_id
            LEFT JOIN roles r ON ur.rol_id = r.id
            """;

//Definimos el String completo que es la consulta directa a la base de datos
    private static final String SQL_BUSCAR_POR_EMAIL = SQL_SELECT_BASE + " WHERE u.email = ?";

    private static final String SQL_BUSCAR_POR_ID = SQL_SELECT_BASE + " WHERE u.id = ?";

    //Que luego se inserta aqui una vez establecida la conexión a la base de datos
    @Override
    public Optional<Usuario> findByEmail(String email) {
        //try-with-resources: cierra automaticamente la conexion  y la consulta al terminar

        try(Connection conn = dataSource.getConnection();
        PreparedStatement pstmt = conn.prepareStatement(SQL_BUSCAR_POR_EMAIL)){

            //Rellenamos el ? numero 1 de la consulta SQL con el email
            pstmt.setString(1, email);

            //Ejecutamos la consulta y guardamos las filas devueltas en 'rs' (ResulSet)

            try(ResultSet rs = pstmt.executeQuery()){
                if (rs.next()){
                    return Optional.of(mapearUsuario(rs));
                }

            }

        }catch (SQLException e){
            log.error("Error SQL al buscar el usuario con email: {}", email, e);

        }
        return Optional.empty();
    }

    @Override
    public Optional<Usuario> findById(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        try (Connection conn = dataSource.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(SQL_BUSCAR_POR_ID)) {
            pstmt.setLong(1, id);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapearUsuario(rs));
                }
            }
        } catch (SQLException e) {
            log.error("Error SQL al buscar el usuario con ID: {}", id, e);
            throw new RuntimeException("Error al buscar usuario por ID", e);
        }
        return Optional.empty();
    }


    //metodo auxiliar que transforma una fila del ResultSet en un objeto usuario

    private Usuario mapearUsuario(ResultSet rs) throws SQLException{
        Usuario usuario = new Usuario();
        usuario.setId(rs.getLong("id"));
        usuario.setNombreUsuario(rs.getString("nombre_usuario"));
        usuario.setEmail(rs.getString("email"));
        usuario.setPasswordHash(rs.getString("password_hash"));
        usuario.setActivo(rs.getBoolean("activo"));
        usuario.setRol(rs.getString("rol"));
        usuario.setCreadoEn(rs.getObject("creado_en", OffsetDateTime.class));
        usuario.setActualizadoEn(rs.getObject("actualizado_en", OffsetDateTime.class));


        return usuario;



    }
}
