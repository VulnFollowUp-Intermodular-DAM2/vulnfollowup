package com.vulnfollowup.backend.conexion;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import io.github.cdimascio.dotenv.Dotenv;

import java.sql.Connection;
import java.sql.SQLException;

public class DatabaseConnection {

    //Pool central unico (static) y protegido (private) para gestionar las conexiones a PostgreSQL
    private static HikariDataSource dataSource;

    //bloque estatico: inicializa el pool de conexiones al arrancar la app y lo deja alerta para responder peticiones
    static {

        try {
            //para leer el archivo .env, se utiliza la libreria Dotenv
            Dotenv dotenv = Dotenv.configure()
                .directory("./")
                .ignoreIfMissing()
                .load();

            //Resolucion dual del archivo .env: si ejecutamos desde la subcarpeta backend/,
            //el archivo .env real esta en la raiz (../). Verificamos si no se cargo la contrasena
            //en el primer intento y, si es asi, lo cargamos desde el directorio padre para trabajar comodamente
            if (dotenv.get("POSTGRES_PASSWORD") == null || dotenv.get("POSTGRES_PASSWORD").isBlank()) {
                Dotenv parentDotenv = Dotenv.configure()
                    .directory("../")
                    .ignoreIfMissing()
                    .load();
                if (parentDotenv.get("POSTGRES_PASSWORD") != null && !parentDotenv.get("POSTGRES_PASSWORD").isBlank()) {
                    dotenv = parentDotenv;
                }
            }

            //host (donde está postgre)
            String host = dotenv.get("DB_HOST","127.0.0.1");

            //puerto de docker
            String port= dotenv.get("DB_PORT", "5433");

            //nombre de la base de datos
            String dbName= dotenv.get("DB_NAME", "vulnfollowup_dev");

            //usuario de la base de datos
            String user = dotenv.get("POSTGRES_USER", "vulnfollowup_local_user");

            String password = dotenv.get("POSTGRES_PASSWORD" , "");

            HikariConfig config = new HikariConfig();

            //url DE POSTGRESQL
            config.setJdbcUrl("jdbc:postgresql://" + host + ":" + port + "/" + dbName);

            //le pasamos usuario y contraseña

            config.setUsername(user);
            config.setPassword(password);

            //Ajustes de rendimiento y encender pool

            //Maximo de conexiones simultáneas
            config.setMaximumPoolSize(10);

            //Conexiones minimas que siempre estarán esperando en reposo
            config.setMinimumIdle(2);

            //Tiempo maximo de espera en milisegundos (30 segundos) antes de dar error
            config.setConnectionTimeout(30000);

            //Nombre propio de nuestro pool para verlo en los logs
            config.setPoolName("VulnFollowUp-Pool");

            //Activandolo pasandole a la configuracion el datasource
            dataSource = new HikariDataSource(config);

        }catch (Exception e){

            System.err.println("Error al inicializar pool de conexiones: " + e.getMessage());
            e.printStackTrace();

        }



    }

    public static Connection getConnection() throws SQLException{

        if (dataSource== null){
            throw new SQLException("El pool de conexiones no está inicializado");

        }

        return dataSource.getConnection();
    }

    public static void main(String[] args) {
        
            System.out.println("Intentando conectar con la base de datos...");
            try (Connection conn = DatabaseConnection.getConnection()) {
                if (conn != null && !conn.isClosed()) {
                    System.out.println("¡CONEXIÓN EXITOSA con PostgreSQL!");
                    System.out.println("Base de datos: " + conn.getCatalog());

                    // Probamos nuestro UsuarioDaoJdbcImpl contra los datos reales de Docker
                    com.vulnfollowup.backend.dao.UsuarioDao usuarioDao = new com.vulnfollowup.backend.dao.UsuarioDaoJdbcImpl();

                    System.out.println("Prueba 1 (Login correcto): " +
                        usuarioDao.autenticar("admin@vulnfollowup.local", "Admin#Vuln2026!"));

                    System.out.println("Prueba 2 (Clave errónea):  " +
                        usuarioDao.autenticar("admin@vulnfollowup.local", "ClaveFalsa123"));
                }
            } catch (SQLException e) {
                System.err.println("Fallo al conectar: " + e.getMessage());
                e.printStackTrace();
            }
        }



}

