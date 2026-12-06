package com.vulnfollowup.backend.dto;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;


@JsonInclude(JsonInclude.Include.NON_NULL)

public record HealthResponseDto(
    String service,
    String timestamp,
    String status,
    String database,
    String databaseCatalog
) {
    private static final String SERVICE_NAME = "VulnFollowUp Backend API";

    public static HealthResponseDto up(String databaseCatalog){
        return

        new HealthResponseDto(SERVICE_NAME, OffsetDateTime.now(ZoneOffset.UTC).toString(), "UP", "CONNECTED",
            databaseCatalog);
    }


    public static HealthResponseDto degraded(){
        return new HealthResponseDto(SERVICE_NAME, OffsetDateTime.now(ZoneOffset.UTC).toString(), "DEGRADED", "DISCONNECTED", null);

    }

    // Evita que Jackson interprete 'isUp()' como getter booleano y añada un campo extra "up" al JSON
    @JsonIgnore

    public boolean isUp(){
        return
            "UP".equals(status);
    }
}
