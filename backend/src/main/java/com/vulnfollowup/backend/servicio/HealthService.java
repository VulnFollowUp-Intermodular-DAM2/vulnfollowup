package com.vulnfollowup.backend.servicio;
import com.vulnfollowup.backend.dto.HealthResponseDto;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import javax.sql.DataSource;
import java.sql.Connection;
import org.slf4j.Logger;


@Service
public class HealthService {

    private static final Logger log = LoggerFactory.getLogger(HealthService.class);

    //Evita que la petición se quede colgada si la base de datos no responde

    private static final int VALIDATION_TIMEOUT_SECONDS = 2;

    private final DataSource dataSource;

    public HealthService(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    //Comprobar la salud de la conexión, ver si esta activa y funcionando

public HealthResponseDto checkHealth(){
        try(Connection conn = dataSource.getConnection()){
            if (conn != null && conn.isValid(VALIDATION_TIMEOUT_SECONDS)){
                return HealthResponseDto.up(conn.getCatalog());
            }

            log.warn("Comprobación de salud fallida: la conexión con la base de datos no es válida.");
            return  HealthResponseDto.degraded();

            //Contempla cualquier otra excepción que pueda suceder al conectar, como docker apagado, etc

        } catch (Exception e) {
            log.error("Fallo de salud al comprobar conexión con la base de datos : {} ", e.getMessage());
            return  HealthResponseDto.degraded();
        }

}


}





