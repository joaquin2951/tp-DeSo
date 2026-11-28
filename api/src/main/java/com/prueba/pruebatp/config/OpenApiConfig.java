package com.prueba.pruebatp.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Datos generales que muestra Swagger UI (http://localhost:8080/swagger-ui.html). */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI documentacionApi() {
        return new OpenAPI().info(new Info()
                .title("Capit@l Humano - API")
                .version("1.0")
                .description("API REST del sistema de evaluación de candidatos. "
                        + "TP Desarrollo de Software 2026 - UTN FRSF - Grupo 15."));
    }
}
